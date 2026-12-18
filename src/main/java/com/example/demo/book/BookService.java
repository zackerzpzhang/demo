package com.example.demo.book;

import com.example.demo.book.dto.BookRequest;
import com.example.demo.book.dto.BookResponse;
import com.example.demo.book.mapper.BookMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BookService {

    private final BookRepository repository;
    private final BookMapper mapper;

    public BookService(BookRepository repository, BookMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @PostConstruct
    public void init() {
        // Seed some data when the table is empty.
        if (repository.count() == 0) {
            repository.save(new BookEntity("Effective Java", "Joshua Bloch", "2008-05-28", "978-0134685991"));
            repository.save(new BookEntity("Clean Code", "Robert C. Martin", "2008-08-01", "978-0132350884"));
        }
    }

    public BookResponse createFromRequest(BookRequest req) {
        BookEntity entity = repository.save(mapper.requestToEntity(req));
        return mapper.entityToResponse(entity);
    }

    public Optional<BookResponse> updateFromRequest(Long id, BookRequest req) {
        return repository.findById(id).map(existing -> {
            existing.setTitle(req.getTitle());
            existing.setAuthor(req.getAuthor());
            existing.setPublishedDate(req.getPublishedDate());
            existing.setIsbn(req.getIsbn());
            return mapper.entityToResponse(repository.save(existing));
        });
    }

    public List<BookResponse> findAllResponses() {
        return repository.findAll().stream().map(mapper::entityToResponse).toList();
    }

    public Page<BookResponse> findPageResponses(int page, int size) {
        return repository.findAll(PageRequest.of(page, size)).map(mapper::entityToResponse);
    }

    public Optional<BookResponse> findResponseById(Long id) {
        return repository.findById(id).map(mapper::entityToResponse);
    }

    public List<BookResponse> searchResponses(String q) {
        return repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCaseOrIsbnContainingIgnoreCase(q, q, q)
                .stream().map(mapper::entityToResponse).toList();
    }

    public boolean delete(Long id) {
        if (!repository.existsById(id)) {
            return false;
        }
        repository.deleteById(id);
        return true;
    }
}
