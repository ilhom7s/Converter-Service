package com.file.converter.ServiceTests;

import com.file.converter.services.PngOrJpgConverterService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PngOrJpgConverterTest {
    private PngOrJpgConverterService pngService;
    @BeforeEach
    void setUp(){
        pngService =new PngOrJpgConverterService();
    }
    @Test
    void supports(){
        boolean result = pngService.supportsFile("image/jpg");
        assertEquals(true,result);
    }
    @Test
    void supportsFalse(){
        boolean result = pngService.supportsFile("file/docx");
        assertEquals(false,result);
    }
    @Test
    void convertSuccess() throws Exception{
        byte[] pdf = pngService.convert(createPng(200,100));
        try(PDDocument pdfDocument = Loader.loadPDF(pdf)){
            assertEquals(1,pdfDocument.getNumberOfPages());
        }
    }
    private byte[] createPng(int width,int height) throws IOException {
        BufferedImage bufferedImage = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        try(ByteArrayOutputStream out = new ByteArrayOutputStream()){
            ImageIO.write(bufferedImage,"png",out);
            return out.toByteArray();
        }
    }
}
