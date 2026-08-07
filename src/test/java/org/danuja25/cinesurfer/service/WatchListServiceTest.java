package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListRepository;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.mapper.WatchListMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WatchListServiceTest {

    @Mock
    private WatchListRepository watchListRepository;

    @Mock
    private WatchListMapper watchListMapper;

    @InjectMocks
    private WatchListService watchListService;

    @Test
    void removeFromWatchListDelegatesToRepository() {
        long id = 1L;

        watchListService.removeFromWatchList(id);

        verify(watchListRepository, times(1)).deleteById(id);
    }
}
