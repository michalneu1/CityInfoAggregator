package com.cityinfoaggregator.infoservice.dto;

import java.util.List;

public record WikipediaResponse(Query query) {

    public record Query(List<Page> pages) {
    }

    public record Page(
            String title,
            String extract,
            String fullurl,
            Integer index,
            Thumbnail thumbnail) {
    }

    public record Thumbnail(String source) {
    }
}
