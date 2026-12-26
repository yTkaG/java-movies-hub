package ru.practicum.moviehub.store;

import ru.practicum.moviehub.model.Movie;

import java.util.*;

public class MoviesStore {
    private final Map<Integer, Movie> movies = new HashMap<>();
    private int id = 1;

    public void add(String title, int year) {
        movies.put(id, new Movie(title, year));
        id++;
    }

    public List<Movie> getAll() {
        return new ArrayList<>(movies.values());
    }

    public Optional<Movie> findById(int id) {
        return Optional.ofNullable(movies.get(id));
    }

    public boolean remove(int id) {
        return movies.remove(id) != null;
    }

    public void removeAll() {
        movies.clear();
    }

    public List<Movie> findByYear(int year) {
        return movies.values().stream()
                .filter(m -> m.getYear() == year)
                .toList();
    }
}