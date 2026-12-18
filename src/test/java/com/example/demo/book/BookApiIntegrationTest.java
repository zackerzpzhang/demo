package com.example.demo.book;

import com.example.demo.book.dto.BookRequest;
import com.example.demo.book.dto.BookResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class BookApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    public void smokeTestCrud() {
        RestTemplate rest = new RestTemplate();
        String base = "http://localhost:" + port + "/api/books";

        // list (paged response)
        ResponseEntity<BookPage> listResp = rest.getForEntity(base, BookPage.class);
        Assertions.assertEquals(HttpStatus.OK, listResp.getStatusCode());

        int before = listResp.getBody() != null && listResp.getBody().getContent() != null
                ? listResp.getBody().getContent().size() : 0;

        // create
        BookRequest create = new BookRequest();
        create.setTitle("Test Driven");
        create.setAuthor("Kent Beck");
        create.setPublishedDate("2003-01-01");
        create.setIsbn("isbn-tdb");

        ResponseEntity<BookResponse> createResp = rest.postForEntity(base, create, BookResponse.class);
        Assertions.assertEquals(HttpStatus.CREATED, createResp.getStatusCode());
        BookResponse created = createResp.getBody();
        Assertions.assertNotNull(created);
        Assertions.assertNotNull(created.getId());

        // get
        ResponseEntity<BookResponse> getResp = rest.getForEntity(base + "/" + created.getId(), BookResponse.class);
        Assertions.assertEquals(HttpStatus.OK, getResp.getStatusCode());
        Assertions.assertEquals("Test Driven", getResp.getBody().getTitle());

        // search
        ResponseEntity<BookResponse[]> searchResp = rest.getForEntity(
                base + "?q={q}", BookResponse[].class, "Test Driven");
        Assertions.assertEquals(HttpStatus.OK, searchResp.getStatusCode());
        Assertions.assertNotNull(searchResp.getBody());
        Assertions.assertEquals(1, searchResp.getBody().length);

        // update
        create.setTitle("TDD Updated");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<BookRequest> putReq = new HttpEntity<>(create, headers);
        ResponseEntity<BookResponse> putResp = rest.exchange(
                base + "/" + created.getId(), HttpMethod.PUT, putReq, BookResponse.class);
        Assertions.assertEquals(HttpStatus.OK, putResp.getStatusCode());
        Assertions.assertEquals("TDD Updated", putResp.getBody().getTitle());

        // delete
        ResponseEntity<Void> delResp = rest.exchange(
                base + "/" + created.getId(), HttpMethod.DELETE, null, Void.class);
        Assertions.assertEquals(HttpStatus.NO_CONTENT, delResp.getStatusCode());

        // final list
        ResponseEntity<BookPage> listAfter = rest.getForEntity(base, BookPage.class);
        Assertions.assertEquals(HttpStatus.OK, listAfter.getStatusCode());
        int after = listAfter.getBody() != null && listAfter.getBody().getContent() != null
                ? listAfter.getBody().getContent().size() : 0;
        Assertions.assertEquals(before, after);
    }

    static class BookPage {
        private List<BookResponse> content;

        public List<BookResponse> getContent() {
            return content;
        }

        public void setContent(List<BookResponse> content) {
            this.content = content;
        }
    }
}
