/*
package net.k2.controller;

import org.springframework.boot.actuate.web.BasicErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;

@RestController
public class CustomErrorController extends BasicErrorController {

    @Override
    @RequestMapping(value = "${error.path:/error}", produces = "text/html")
    public ModelAndView errorHtml(HttpServletRequest request) {
        if (request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) == null) {
            // do not allow the user to call this action directly
            return new ModelAndView("redirect:");
        }
        return super.errorHtml(request);
    }

}
*/