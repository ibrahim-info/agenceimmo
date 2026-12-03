package tn.com.agenceimmo.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

    @RestController
    @RequestMapping("/api")
    public class TestController
    {

        @GetMapping("/mani")
        public String mani()
        {
            return "API de l'AgenceImmo Opérationnelle Pour Gérer la Communication Entre Front et Back de Notre Application!";
        }
    }

