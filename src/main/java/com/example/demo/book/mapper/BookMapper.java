package com.example.demo.book.mapper;

import com.example.demo.book.BookEntity;
import com.example.demo.book.dto.BookRequest;
import com.example.demo.book.dto.BookResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BookMapper {
    @Mapping(target = "id", ignore = true)
    BookEntity requestToEntity(BookRequest request);

    BookResponse entityToResponse(BookEntity entity);
}
