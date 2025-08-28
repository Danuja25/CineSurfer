package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.handler.TagHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TagService {
    @Autowired
    private TagHandler tagHandler;

    public List<Tag> search(String name) {
        return tagHandler.searchTags(name);
    }

    public List<Flix> getFlixesForTag(String tagName) {
        return tagHandler.getFlixesForTag(tagName);
    }

    public List<Tag> getFavouriteTags() {
        return tagHandler.getFavouriteTags();
    }

    public void markFavourite(String tagName) {
        tagHandler.updateFavourite(tagName, true);
    }

    public void unmarkFavourite(String tagName) {
        tagHandler.updateFavourite(tagName, false);
    }
}
