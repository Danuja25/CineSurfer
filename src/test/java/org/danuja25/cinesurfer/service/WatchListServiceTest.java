package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.handler.WatchListHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class WatchListServiceTest {

    @Mock
    private WatchListHandler watchListHandler;

    @InjectMocks
    private WatchListService watchListService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void addToWatchListDelegatesToHandler() {
        WatchListItem item = mock(WatchListItem.class);
        when(watchListHandler.addToWatchList(item)).thenReturn(item);

        WatchListItem result = watchListService.addToWatchList(item);

        assertEquals(item, result);
    }

    @Test
    void getWatchListReturnsItemsFromHandler() {
        List<WatchListItem> items = List.of(mock(WatchListItem.class));
        when(watchListHandler.getWatchList()).thenReturn(items);

        List<WatchListItem> result = watchListService.getWatchList();

        assertEquals(items, result);
    }

    @Test
    void removeFromWatchListDelegatesToHandler() {
        long id = 1L;

        watchListService.removeFromWatchList(id);

        verify(watchListHandler, times(1)).removeFromWatchList(id);
    }
}
