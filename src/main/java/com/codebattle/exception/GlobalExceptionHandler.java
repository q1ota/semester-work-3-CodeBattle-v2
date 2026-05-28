package com.codebattle.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.io.IOException;
import java.util.Map;

@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView handleNotFound(NotFoundException ex,
                                       HttpServletRequest req,
                                       HttpServletResponse res) throws IOException {
        log.warn("Not found [{}]: {}", req.getRequestURI(), ex.getMessage());
        if (isAjax(req)) {
            return jsonError(res, HttpServletResponse.SC_NOT_FOUND, ex.getMessage());
        }
        res.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return htmlView("error/404", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleBadRequest(IllegalArgumentException ex,
                                          HttpServletRequest req,
                                          HttpServletResponse res) throws IOException {
        log.warn("Bad request [{}]: {}", req.getRequestURI(), ex.getMessage());
        if (isAjax(req)) {
            return jsonError(res, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        }
        res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return htmlView("error/404", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGeneral(Exception ex,
                                       HttpServletRequest req,
                                       HttpServletResponse res) throws IOException {
        log.error("Unexpected error [{}]: {}", req.getRequestURI(), ex.getMessage(), ex);
        if (isAjax(req)) {
            return jsonError(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера");
        }
        res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return htmlView("error/500", "Что-то пошло не так");
    }

    private ModelAndView jsonError(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(res.getWriter(), Map.of("error", message));
        res.flushBuffer();
        return null;
    }

    private ModelAndView htmlView(String view, String message) {
        ModelAndView mav = new ModelAndView(view);
        mav.addObject("message", message);
        return mav;
    }

    private boolean isAjax(HttpServletRequest req) {
        String accept = req.getHeader("Accept");
        String contentType = req.getContentType();
        String xrw = req.getHeader("X-Requested-With");
        String uri = req.getRequestURI();
        return "XMLHttpRequest".equals(xrw)
            || (accept != null && accept.contains("application/json"))
            || (contentType != null && contentType.contains("application/json"))
            || uri.startsWith("/api/")
            || uri.startsWith("/submissions/");
    }
}
