package com.zimberkik.cinemaintro;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.platform.win32.WinDef.HMODULE;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinDef.LRESULT;
import com.sun.jna.platform.win32.WinDef.WPARAM;
import com.sun.jna.platform.win32.WinUser.HHOOK;
import com.sun.jna.platform.win32.WinUser.LowLevelKeyboardProc;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.File;
import java.util.List;

public class CinemaIntro extends Application {

    private HHOOK hhk;
    private MediaPlayer mediaPlayer;

    @Override
    public void start(Stage primaryStage) {
        setupKeyboardHook(); 

        // Устанавливаем кастомную иконку в панель задач
        try {
            primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/icon.png")));
        } catch (Exception e) {
            System.out.println("Иконка не найдена в ресурсах");
        }

        List<String> args = getParameters().getRaw();
        String videoName = args.isEmpty() ? "pvp189.mp4" : args.get(0);

        File videoFile = new File(videoName);
        if (!videoFile.exists()) {
            System.out.println("Видео не найдено: " + videoFile.getAbsolutePath());
            System.exit(0);
            return;
        }

        Media media = new Media(videoFile.toURI().toString());
        mediaPlayer = new MediaPlayer(media);
        MediaView mediaView = new MediaView(mediaPlayer);

        mediaView.setPreserveRatio(true);
        mediaView.fitWidthProperty().bind(primaryStage.widthProperty());
        mediaView.fitHeightProperty().bind(primaryStage.heightProperty());

        StackPane root = new StackPane(mediaView);
        root.setStyle("-fx-background-color: black;");

        Scene scene = new Scene(root);
        scene.setCursor(Cursor.NONE);

        // Обработка ESC (страховка)
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                mediaPlayer.stop();
                unblockKeys();
                Platform.exit();
                System.exit(0);
            }
        });

        // Обработка окончания видео
        mediaPlayer.setOnEndOfMedia(() -> {
            mediaPlayer.stop();
            unblockKeys();
            Platform.exit();
            System.exit(0);
        });

        primaryStage.initStyle(StageStyle.UNDECORATED);
        primaryStage.setTitle("Cinema Intro");
        primaryStage.setScene(scene);
        primaryStage.setFullScreen(true);
        primaryStage.setFullScreenExitHint("");
        primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);

        primaryStage.show();
        primaryStage.requestFocus();

        mediaPlayer.play();
    }

    private void setupKeyboardHook() {
        Thread hookThread = new Thread(() -> {
            LowLevelKeyboardProc keyboardHook = (nCode, wParam, info) -> {
                if (nCode >= 0) {
                    int vkCode = info.vkCode;
                    
                    // Блокируем Win (0x5B, 0x5C) и Tab (0x09 - для Alt+Tab)
                    if (vkCode == 0x5B || vkCode == 0x5C || vkCode == 0x09) {
                        return new LRESULT(1); 
                    }
                    
                    // Выход по ESC (0x1B)
                    if (vkCode == 0x1B) {
                        Platform.exit();
                        System.exit(0);
                    }

                    // Громкость ВВЕРХ (0x26)
                    if (vkCode == 0x26) {
                        Platform.runLater(() -> {
                            if (mediaPlayer != null) {
                                mediaPlayer.setVolume(Math.min(1.0, mediaPlayer.getVolume() + 0.1));
                            }
                        });
                        return new LRESULT(1);
                    }

                    // Громкость ВНИЗ (0x28)
                    if (vkCode == 0x28) {
                        Platform.runLater(() -> {
                            if (mediaPlayer != null) {
                                mediaPlayer.setVolume(Math.max(0.0, mediaPlayer.getVolume() - 0.1));
                            }
                        });
                        return new LRESULT(1);
                    }
                }
                long ptrVal = Pointer.nativeValue(info.getPointer());
                return User32.INSTANCE.CallNextHookEx(hhk, nCode, wParam, new LPARAM(ptrVal));
            };

            HMODULE hMod = Kernel32.INSTANCE.GetModuleHandle(null);
            hhk = User32.INSTANCE.SetWindowsHookEx(WinUser.WH_KEYBOARD_LL, keyboardHook, hMod, 0);

            WinUser.MSG msg = new WinUser.MSG();
            while (User32.INSTANCE.GetMessage(msg, null, 0, 0) != 0) {
                User32.INSTANCE.TranslateMessage(msg);
                User32.INSTANCE.DispatchMessage(msg);
            }
        });
        hookThread.setDaemon(true);
        hookThread.start();
    }

    private void unblockKeys() {
        if (hhk != null) {
            User32.INSTANCE.UnhookWindowsHookEx(hhk);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}