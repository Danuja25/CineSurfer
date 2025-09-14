package org.danuja25.cinesurfer.service;

import org.apache.commons.lang3.StringUtils;
import org.danuja25.cinesurfer.crawler.*;
import org.danuja25.cinesurfer.dataaccess.model.SurferProps;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.danuja25.cinesurfer.handler.RelevancyHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.IntStream;

@Service
public class MapperService {

    @Autowired
    private final FileService fileService;
    @Autowired
    private final FlixService flixService;
    @Autowired
    private final FlixHandler flixHandler;
    @Autowired
    private final RelevancyHandler relevancyHandler;
    @Autowired
    private final YTSCrawler ytsCrawler;
    @Autowired
    private final SurferProps props;
    @Autowired
    private final ImdbFacade imdbFacade;

    private ReentrantLock mappingLock;
    final boolean loadFromDisk;

    public MapperService(FileService fileService, FlixService flixService, FlixHandler flixHandler, RelevancyHandler relevancyHandler, YTSCrawler ytsCrawler, SurferProps props, ImdbFacade imdbFacade) {
        this.fileService = fileService;
        this.flixService = flixService;
        this.flixHandler = flixHandler;
        this.relevancyHandler = relevancyHandler;
        this.ytsCrawler = ytsCrawler;
        this.props = props;
        this.imdbFacade = imdbFacade;
        this.mappingLock = new ReentrantLock(true);
        loadFromDisk = true;
    }

    public void map() {
        mappingLock.lock();
        try {
            AtomicReference<List<Flix>> diskFlixes = new AtomicReference<>(new ArrayList<>());
            loadMovies(diskFlixes, loadFromDisk);
            List<Flix> repositoryFlixes = new ArrayList<>(flixHandler.getAllFlixesWithoutPosterAndCast());
            List<Flix> newFlixes = fileService.refreshFromDisk(flixHandler, diskFlixes.get(), repositoryFlixes, props.isIncludeIncompleteRecords());

            // Process and save in batches of 100
            int batchSize = 100;
            for (int i = 0; i < newFlixes.size(); i += batchSize) {
                int end = Math.min(i + batchSize, newFlixes.size());
                List<Flix> batch = newFlixes.subList(i, end);
                getMovieDetails(batch);
                deDuplicate(repositoryFlixes, batch);
                imdbFacade.fillFlixData(batch);
                repositoryFlixes.addAll(batch);
                flixHandler.saveAll(batch);
            }
        } finally {
            mappingLock.unlock();
        }
    }

//    public void downloadPosters() {
//        var pendingPosterList = flixService.getAllFlixEntities().stream().filter(flix -> isNull(flix.getPoster()) && nonNull(flix.getImdbId())).toList();
//        posterCrawler.downloadPosters(pendingPosterList);
//    }
//
//    public void downloadCastPhotos() {
//        var pendingPhotoList = castService.getAllCastMemberEntities().stream().filter(member -> isNull(member.getPhoto()) && nonNull(member.getImdbId())).toList();
//        photoCrawler.downloadPosters(pendingPhotoList);
//    }

    public void mapImdbIds() {
        flixService.populateImdbIds();
    }

    public void mapCastAndTags() {
        flixService.populateCastAndTags();
    }

    private void deDuplicate(List<Flix> repositoryFlixes, List<Flix> newFlixes) {
        HashMap<String, Flix> repoFlixMap = new HashMap<>();
        List<Flix> duplicates = new ArrayList<>();
        repositoryFlixes.stream().filter(flix -> StringUtils.isNotBlank(flix.getImdbId())).forEach(flix -> repoFlixMap.put(flix.getImdbId(), flix));
        newFlixes.stream().filter(Objects::nonNull).filter(flix -> StringUtils.isNotBlank(flix.getImdbId())).filter(flix -> repoFlixMap.containsKey(flix.getImdbId())).forEach(flix -> {
            System.out.println("New : " + flix.getPath() + " || Existing: " + repoFlixMap.get(flix.getImdbId()).getPath());
            duplicates.add(flix);
        });
        newFlixes.removeAll(duplicates);
    }

    public void getMovieDetails(List<Flix> flixes) {
        flixService.getSeries(flixes);
        ytsCrawler.getYTSMovies(flixes);
        ytsCrawler.getRarbgMovies(flixes);
        ytsCrawler.getPSAMovies(flixes);
        ytsCrawler.getMovies(flixes);
    }

    private void loadMovies(AtomicReference<List<Flix>> flixes, final boolean loadFromDisk) {
        if (loadFromDisk) {
            List<Character> omitDrives = Arrays.stream(props.getOmitDrives().split(",")).map(d -> d.charAt(0)).toList();
            IntStream.rangeClosed(props.getStartDrive().charAt(0), props.getEndDrive().charAt(0)).filter(c -> !omitDrives.contains((char) c)).forEach(c -> {
                try {
                    flixes.get().addAll(fileService.listFiles((char) c + ":/"));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            List<String> otherLocations = Arrays.stream(props.getOtherLocations().split(",")).map(String::trim).toList();
            otherLocations.forEach(location -> {
                try {
                    flixes.get().addAll(fileService.listFiles(location));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        } else {
            flixHandler.getFlixesWithoutImdbid();
        }

    }

    public void calculateRelevancies() {
        relevancyHandler.calculateRelevancies();
    }
}
