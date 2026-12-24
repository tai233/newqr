package com.factory.andon.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.web.util.UriComponentsBuilder;

public record Paging<T>(List<T> items, int number, int pages, int total, String query) {
    public static final int PER_PAGE = 10;

    public static <T> Paging<T> of(List<T> all, int page, HttpServletRequest req) {
        int pages = (all.size() + PER_PAGE - 1) / PER_PAGE;
        int n = Math.max(0, Math.min(page, pages - 1));
        int from = n * PER_PAGE;
        return new Paging<>(all.subList(from, Math.min(from + PER_PAGE, all.size())), n, pages, all.size(),
            req.getQueryString());
    }

    public String url(int page) {
        return UriComponentsBuilder.newInstance().query(query).replaceQueryParam("page", page).build().toUriString();
    }

    public List<Integer> window() {
        return IntStream.rangeClosed(Math.max(0, number - 2), Math.min(pages - 1, number + 2)).boxed().toList();
    }
}
