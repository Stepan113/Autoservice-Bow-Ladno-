package org.lab.kpoproject.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.lab.kpoproject.dto.ResponseMessage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SecurityResponseWriter {

    private final ObjectMapper mapper = new ObjectMapper();

    public void write(
            final HttpServletResponse response,
            final HttpStatus status,
            final String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getWriter(),
                new ResponseMessage(message, status));
    }
}
