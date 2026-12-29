// exception/ApiExceptionHandler.java
package com.pubquiz.backend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(UsernameTakenException.class)
    public ResponseEntity<Void> usernameTaken() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Void> invalidCredentials() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Void> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @ExceptionHandler(InvalidGameStateException.class)
    public ResponseEntity<Void> handleInvalidGameState() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    @ExceptionHandler(QuizNotFoundException.class)
    public ResponseEntity<Void> quizNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    @ExceptionHandler(PlayerNameTakenException.class)
    public ResponseEntity<Void> playerNameTaken() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    // 422, want 409 betekent al "naam bezet"
    @ExceptionHandler(AvatarTakenException.class)
    public ResponseEntity<Void> avatarTaken() {
        return ResponseEntity.status(422).build();
    }

    @ExceptionHandler(InvalidQuestionException.class)
    public ResponseEntity<Void> invalidQuestion() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    @ExceptionHandler(InvalidMediaException.class)
    public ResponseEntity<Void> invalidMedia() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Void> uploadTooLarge() {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
    }

    @ExceptionHandler(GameFinishedException.class)
    public ResponseEntity<Void> gameFinished() {
        return ResponseEntity.status(HttpStatus.GONE).build();
    }
}