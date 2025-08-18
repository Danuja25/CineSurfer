package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static java.util.Objects.nonNull;

@Service
public class FlixHandler {

    @Autowired
    private FlixRepository flixRepository;
    private FlixMapper flixMapper;

    public FlixHandler(FlixRepository flixRepository) {
        this.flixRepository = flixRepository;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public Flix getFlix(String name) {
        return flixMapper.daoToDto(flixRepository.findByNameWithDetails(name));
    }

    public List<Flix> getAllFlixes() {
        return flixRepository.findAllWithDetails().stream().map(flixMapper::daoToDto).toList();
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixRepository.findAll().stream().toList();
    }

    public List<Flix> getFlixesWithoutImdbid() {
        return flixRepository.findByImdbIdIsNullWithDetails().stream().filter(Objects::nonNull).map(flixMapper::daoToDto).toList();
    }

    public List<Flix> getFlixes(FlixSearchParams params) {
        Pageable paging = PageRequest.of(params.getPageNo(), params.getPageSize(), getSortOrder(params));
        if(nonNull(params.getName()) && !params.getName().isBlank()){
            return flixRepository
                    .findByNameContainingIgnoreCaseWithDetails(params.getName(), paging)
                    .stream()
                    .filter(Objects::nonNull)
                    .map(flixMapper::daoToDto)
                    .toList();
        }
        return List.of();
    }

    public void addFlix(Flix flix) {
        flixRepository.save(flixMapper.dtoToDao(flix));
    }

    public void saveAll(List<Flix> flixes) {
        flixes.stream().filter(Objects::nonNull).forEach(flix -> flixRepository.save(flixMapper.dtoToDao(flix)));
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
