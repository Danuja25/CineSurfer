package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import static java.util.Objects.nonNull;

@Service
public class FlixHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(FlixHandler.class);

    @Autowired
    private FlixRepository flixRepository;
    private FlixMapper flixMapper;

    public FlixHandler(FlixRepository flixRepository) {
        this.flixRepository = flixRepository;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public Flix getFlix(String name) {
        return flixMapper.daoToDto(flixRepository.findByName(name));
    }

    @Deprecated
    public List<Flix> getAllFlixes() {
        LOGGER.warn("getAllFlixes() is deprecated. Use paginated version instead.");
        return getAllFlixes(PageRequest.of(0, 50)).getContent();
    }

    public Page<Flix> getAllFlixes(Pageable pageable) {
        return flixRepository.findAll(pageable).map(flixMapper::daoToDto);
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixRepository.findAll().stream().toList();
    }

    public List<Flix> getFlixesWithoutImdbid() {
        return flixRepository.findByImdbIdIsNull().stream().filter(Objects::nonNull).map(flixMapper::daoToDtoWithoutPosterAndCast).toList();
    }

    public List<Flix> getAllFlixesWithoutPosterAndCast() {
        return flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();
    }

    public Stream<Flix> streamAllFlixes() {
        return flixRepository.findAll().stream().map(flixMapper::daoToDto);
    }

    public List<Flix> getFlixes(FlixSearchParams params) {
        var page = Math.max(0, params.getPageNo() - 1);
        var paging = PageRequest.of(page, params.getPageSize(), getSortOrder(params));
        var idPage = flixRepository.pageIdsByName(params.getName(), paging);
        if (idPage.isEmpty()) return List.of();

        if(nonNull(params.getName()) && !params.getName().isBlank()){
            return flixRepository
                    .findByIdIn(idPage.getContent())
                    .stream()
                    .filter(Objects::nonNull)
                    .map(flixMapper::daoToDto)
                    .toList();
        }
        return flixRepository
                .findAllWithPaging(paging)
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDto)
                .toList();
    }

    public Flix addFlix(Flix flix) {
        FlixEntity flixEntity = flixMapper.dtoToDao(flix);
        PosterEntity poster = flixEntity.getPoster();
        if (poster != null) {
            if (poster.getImage() != null && poster.getImage().length > 0) {
                poster.setFlix(flixEntity);
            } else {
                LOGGER.warn("Poster for {} not saved due to missing image data", flixEntity.getName());
                flixEntity.setPoster(null);
            }
        }
        FlixEntity saved = flixRepository.save(flixEntity);
        return flixMapper.daoToDto(saved);
    }

    public Optional<Flix> updateFlix(long id, Flix flix) {
        return flixRepository.findById(id).map(existing -> {
            FlixEntity updated = flixMapper.dtoToDao(flix);
            updated.setId(existing.getId());
            PosterEntity poster = updated.getPoster();
            if (poster != null) {
                if (poster.getImage() != null && poster.getImage().length > 0) {
                    poster.setFlix(updated);
                } else {
                    LOGGER.warn("Poster for {} not saved due to missing image data", updated.getName());
                    updated.setPoster(null);
                }
            }
            FlixEntity saved = flixRepository.save(updated);
            return flixMapper.daoToDto(saved);
        });
    }

    public void saveAll(List<Flix> flixes) {
        flixes.stream()
              .filter(Objects::nonNull)
              .map(flixMapper::dtoToDao)
              .forEach(flixEntity -> flixRepository.save(flixEntity));
    }

    public void updateImdbId(long flixId, String imdbId) {
        flixRepository.findById(flixId).ifPresent(flix -> {
            flix.setImdbId(imdbId);
            flixRepository.save(flix);
        });
    }

//    public Page<EmployeeProjectView> findEmployeeProjectsExampleMatcher(EmployeeRequestDTO employeeRequestDTO)
//    {
//        /* Build Search object */
//        EmployeeProjectView employeeProjectView=new EmployeeProjectView();
//        employeeProjectView.setEmployeeId(employeeRequestDTO.getEmployeeId());
//        employeeProjectView.setLastName(employeeRequestDTO.getFilterText());
//        employeeProjectView.setFirstName(employeeRequestDTO.getFilterText());
//        try
//        {
//            employeeProjectView.setProjectId(Long.valueOf(employeeRequestDTO.getFilterText()));
//            employeeProjectView.setProjectBudget(Double.valueOf(employeeRequestDTO.getFilterText()));
//        }
//        catch (Exception e)
//        {
//            log.debug("Supplied filter text is not a Number");
//        }
//        employeeProjectView.setProjectName(employeeRequestDTO.getFilterText());
//        employeeProjectView.setProjectLocation(employeeRequestDTO.getFilterText());
//
//        /* Build Example and ExampleMatcher object */
//        ExampleMatcher customExampleMatcher = ExampleMatcher.matchingAny()
//                                                            .withMatcher("firstName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("lastName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectId", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectLocation", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectBudget", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase());
//
//        Example<EmployeeProjectView> employeeExample= Example.of(employeeProjectView, customExampleMatcher);
//
//        /* Get employees based on search criteria*/
//        return employeeProjectViewRepository.findAll(employeeExample, PageRequest.of(employeeRequestDTO.getCurrentPageNumber(),
//                employeeRequestDTO.getPageSize(), Sort.by(employeeRequestDTO.getSortColumnName()).descending()));
//    }

    private static Sort getSortOrder(FlixSearchParams params) {
        if(params.getSortBy().isBlank()){
            return Sort.by("name")
                       .ascending();
        } else if(params.getSortOrder().equalsIgnoreCase("asc")){
            return Sort.by(params.getSortBy())
                       .ascending();
        } else if(params.getSortOrder().equalsIgnoreCase("desc")){
            return Sort.by(params.getSortBy())
                       .descending();
        }
        return Sort.by(params.getSortBy())
                   .ascending();
    }
}
