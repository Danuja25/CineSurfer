package org.danuja25.cinesurfer.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.qpid.proton.codec.security.SaslOutcomeType;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.danuja25.cinesurfer.util.PathNormalizer;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.util.Objects.isNull;

@Slf4j
@Service
public class FileService {
    private final PathNormalizer pathNormalizer;

    public FileService(PathNormalizer pathNormalizer) {
        this.pathNormalizer = pathNormalizer;
    }

    public List<Flix> listFiles(String dir) throws IOException {
        log.info(dir);
        try (var fileList = Files.list(Path.of(dir))) {
            return fileList.map(this::createFlix).filter(Objects::nonNull).collect(Collectors.toList());
        }
    }

    public List<Flix> refreshFromDisk(
            final FlixHandler flixHandler,
            final List<Flix> flixFromDisk,
            final List<Flix> flixFromRepo,
            final boolean includeIncompleteRecords) {

        // Use normalized paths for comparison
        final var pathsFromDisk = new ArrayList<String>();
        final var pathsFromRepo = new ArrayList<String>();
        final var newFlixes = new ArrayList<Flix>();

        flixFromDisk.forEach(flix -> {
            String normalizedPath = pathNormalizer.normalize(flix.getPath());
            pathsFromDisk.add(normalizedPath);
        });
        flixFromRepo.forEach(flix -> {
            String normalizedPath = pathNormalizer.normalize(flix.getPath());
            pathsFromRepo.add(normalizedPath);
        });

        // Mark deleted flixes (in repo but not on disk, and without imdbId)
        flixFromRepo.stream()
                .filter(flix -> isNull(flix.getImdbId()))
                .filter(flix -> {
                    String normalizedPath = pathNormalizer.normalize(flix.getPath());
                    return !pathsFromDisk.contains(normalizedPath);
                })
                .forEach(flix -> {
                    flix.setDeleted(true);
                    log.info("Marking as deleted: {} {}", flix.getName(), flix.getPath());
                });

        // Find new flixes (on disk but not in repo)
        flixFromDisk.stream()
                .filter(flix -> {
                    String normalizedPath = pathNormalizer.normalize(flix.getPath());
                    return !pathsFromRepo.contains(normalizedPath);
                })
                .forEach(flix -> {
                    var windowsPath = pathNormalizer.toWindowsPath(flix.getPath());
                    flix.setPath(windowsPath);
                    newFlixes.add(flix);
                    log.info("Added: {} {}", flix.getName(), flix.getPath());
                });

        log.info("Added count : {}", newFlixes.size());
        flixHandler.saveAll(flixFromRepo);
        if (includeIncompleteRecords) {
            List<Flix> incompleteFlixes = flixFromRepo.stream()
                    .filter(flix -> isNull(flix.getImdbId()))
                    .filter(flix -> !flix.isDeleted()) // Don't include deleted ones
                    .toList();

            log.info("Including {} incomplete records", incompleteFlixes.size());
            newFlixes.addAll(incompleteFlixes);
        }
        return newFlixes;
    }

    private Flix createFlix(final Path filePath) {
        BigDecimal size;
        File file = new File(filePath.toString());
        try {
            if (!file.isHidden()) {
                if (FileUtils.isDirectory(file)) {
                    size = new BigDecimal(FileUtils.sizeOfDirectory(file));
                } else {
                    size = new BigDecimal(FileUtils.sizeOf(file));
                }
                var sizeInGB = size.divide(new BigDecimal(1024 * 1024 * 1024), RoundingMode.FLOOR)
                        .setScale(2, RoundingMode.CEILING);
                return new Flix(
                        filePath.getFileName().toString(),
                        filePath.getRoot().toString(),
                        filePath.toAbsolutePath().toString(),
                        sizeInGB
                );
            }
        } catch (Exception e) {
            log.info("Error while creating flix: {}", e.getMessage());
        }
        return null;
    }
}