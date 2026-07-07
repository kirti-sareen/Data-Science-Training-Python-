package com.kirti.jobsearch.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * When the React build is packaged into the jar, deep links like
 * /applications/3 must serve index.html and let the client router take over.
 */
@Controller
public class SpaForwardingController {

    @GetMapping({"/applications", "/applications/{id:\\d+}", "/resume", "/network", "/interview"})
    public String forward() {
        return "forward:/index.html";
    }
}
