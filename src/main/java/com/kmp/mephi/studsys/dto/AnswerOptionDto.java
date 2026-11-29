package com.kmp.mephi.studsys.dto;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record AnswerOptionDto(Long id, String text, Boolean correct) {}
