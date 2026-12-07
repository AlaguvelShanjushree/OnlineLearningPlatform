package com.onlinelearning.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "QUIZ_QUESTIONS")
@Getter @Setter
public class QuizQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "QUESTION_ID")
    private Long id;

    @Column(name = "QUIZ_ID", nullable = false)
    private Long quizId;

    @Column(name = "QUESTION_TEXT", nullable = false)
    private String questionText;

    @Column(name = "OPTION_A", nullable = false)
    private String optionA;

    @Column(name = "OPTION_B", nullable = false)
    private String optionB;

    @Column(name = "OPTION_C")
    private String optionC;

    @Column(name = "OPTION_D")
    private String optionD;

    @Column(name = "CORRECT_OPTION", nullable = false)
    private String correctOption;

    @Column(name = "MARKS", nullable = false)
    private BigDecimal marks;
}
