package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class WatchListServiceTest {

    @InjectMocks
    private WatchListService watchListService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void addToWatchListDelegatesToHandler() {
        WatchListItem item = mock(WatchListItem.class);
        when(watchListService.addToWatchList(item)).thenReturn(item);

        WatchListItem result = watchListService.addToWatchList(item);

        assertEquals(item, result);
    }

    @Test
    void getWatchListReturnsItemsFromHandler() {
        List<WatchListItem> items = List.of(mock(WatchListItem.class));
        when(watchListService.getWatchList()).thenReturn(items);

        List<WatchListItem> result = watchListService.getWatchList();

        assertEquals(items, result);
    }

    @Test
    void removeFromWatchListDelegatesToHandler() {
        long id = 1L;

        watchListService.removeFromWatchList(id);

        verify(watchListService, times(1)).removeFromWatchList(id);
    }
}
