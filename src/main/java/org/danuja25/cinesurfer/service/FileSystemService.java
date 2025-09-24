package org.danuja25.cinesurfer.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.danuja25.cinesurfer.dataaccess.model.SurferProps;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class FileSystemService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileSystemService.class);

    private final SurferProps props;
    private final FileService fileService;

    public FileSystemService(SurferProps props, FileService fileService) {
        this.props = props;
        this.fileService = fileService;
    }

    @Async
    public CompletableFuture<List<Flix>> scanFileSystem() {
        List<Flix> allFlixes = new ArrayList<>();
        List<Character> drives = getDrivesToScan();
        drives.parallelStream().forEach(drive -> {
            try {
                List<Flix> driveFlixes = scanDrive(drive + ":/");
                synchronized (allFlixes) {
                    allFlixes.addAll(driveFlixes);
                }
            } catch (IOException e) {
                LOGGER.error("Failed to scan drive {}: {}", drive, e.getMessage());
            }
        });
        getAdditionalLocations().parallelStream().forEach(location -> {
            try {
                List<Flix> locationFlixes = fileService.listFiles(location);
                synchronized (allFlixes) {
                    allFlixes.addAll(locationFlixes);
                }
            } catch (IOException e) {
                LOGGER.error("Failed to scan location {}: {}", location, e.getMessage());
            }
        });
        return CompletableFuture.completedFuture(allFlixes);
    }

    private List<Character> getDrivesToScan() {
        List<Character> omit = props.getOmitDrives() == null ? List.of() : props.getOmitDrives().chars()
                .mapToObj(c -> Character.toUpperCase((char) c))
                .filter(Character::isLetter)
                .collect(Collectors.toList());
        List<Character> drives = new ArrayList<>();
        if (props.getStartDrive() != null && props.getEndDrive() != null) {
            char start = props.getStartDrive().charAt(0);
            char end = props.getEndDrive().charAt(0);
            for (char c = Character.toUpperCase(start); c <= Character.toUpperCase(end); c++) {
                if (!omit.contains(c)) {
                    drives.add(c);
                }
            }
        }
        return drives;
    }

    private List<String> getAdditionalLocations() {
        if (props.getOtherLocations() == null || props.getOtherLocations().isBlank()) {
            return Collections.emptyList();
        }
        String[] locations = props.getOtherLocations().split(",");
        List<String> result = new ArrayList<>();
        for (String location : locations) {
            String trimmed = location.trim();
            if (!trimmed.isBlank()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private List<Flix> scanDrive(String path) throws IOException {
        return fileService.listFiles(path);
    }
}
