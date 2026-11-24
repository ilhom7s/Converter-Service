package com.file.converter.ServiceTests;

import com.file.converter.services.TxtConverterToPdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TxtConverterTest {
    private TxtConverterToPdf txtConverterToPdf;
    @BeforeEach
    void setUp(){
        txtConverterToPdf = new TxtConverterToPdf();
    }
    @Test
    void supportsFileTrue(){
        boolean result = txtConverterToPdf.supportsFile("text/plain");
        assertEquals(true,result);
    }
    @Test
    void supportsFileFalse(){
        boolean result = txtConverterToPdf.supportsFile("png/image");
        assertEquals(false,result);
    }
    @Test
    void convertFileToPdf() throws Exception{
        byte[] content = "hello".getBytes(StandardCharsets.UTF_8);
        byte[] pdf = txtConverterToPdf.convert(content);
        try(PDDocument pdDocument = Loader.loadPDF(pdf)){
            assertEquals(1,pdDocument.getNumberOfPages());
            assertTrue(new PDFTextStripper().getText(pdDocument).contains("hello"));
        }
    }
}
