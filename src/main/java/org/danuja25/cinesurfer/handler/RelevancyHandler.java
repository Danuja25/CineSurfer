package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyRepository;
import org.danuja25.cinesurfer.datatransfer.Relevancy;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.danuja25.cinesurfer.mapper.RelevancyMapper;
import org.danuja25.cinesurfer.relevancy.MovieRelevancyService;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Service
public class RelevancyHandler {

    @Autowired
    private RelevancyRepository relevancyRepository;

    @Autowired
    private FlixRepository flixRepository;
    private FlixMapper flixMapper;

    @Autowired
    private MovieRelevancyService relevancyService;
    private RelevancyMapper relevancyMapper;

    public RelevancyHandler() {
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
        this.relevancyMapper = Mappers.getMapper(RelevancyMapper.class);
    }

    public void calculateRelevancies() {
        var allRelevancies = new ArrayList<RelevancyEntity>();
        var firstEntities = flixRepository.findAll().stream().map(flixMapper::daoToDto).toList();
        var secondEntities = flixRepository.findAll().stream().map(flixMapper::daoToDto).toList();

        firstEntities
                .forEach(flix -> {
                    var flixRelevancies = secondEntities.stream()
                            .map(f -> {
                                var score = relevancyService.calculateRelevancySymmetric(flix, f);
                                return new Relevancy(null, flix, f, score);
                            })
                            .map(relevancyMapper::dtoToDao)
                            .toList();
                    allRelevancies.addAll(flixRelevancies);
                });

        relevancyRepository.saveAll(allRelevancies);
    }

}
