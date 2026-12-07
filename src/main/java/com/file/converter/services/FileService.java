package com.file.converter.services;
import com.file.converter.constants.Constants;
import com.file.converter.entity.OutBoxMessage;
import com.file.converter.exceptions.FailedException;
import com.file.converter.repository.OutBoxMessageRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
@AllArgsConstructor
@Slf4j
public class FileService {
    private final MinioService minioService;
    private final List<Converter> converters;
    private final OutBoxMessageRepository outBoxMessageRepository;
    private final Tika tika;

    private String cleanName(String path) {
        String normalized = path.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        return slash >= 0 ? normalized.substring(slash + 1) : normalized;
    }

    private String uniqueName(String name, Set<String> used) {
        if (used.add(name)) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        int i = 1;
        String candidate;
        do {
            candidate = base + "_" + i++ + ext;
        } while (!used.add(candidate));
        return candidate;
    }

    private String withoutUuid(String filePath) {
        int slash = filePath.indexOf(Constants.SLASH);
        return slash >= 0 ? filePath.substring(slash + 1) : filePath;
    }

    private void saveResult(byte[] content, String filePath,String fileKey){
        minioService.uploadFile(filePath,content);
        try {
            OutBoxMessage outBoxMessage = new OutBoxMessage();
            outBoxMessage.setPublishAt(Instant.now());
            outBoxMessage.setFileKey(fileKey);
            outBoxMessage.setPayLoad(filePath);
            outBoxMessageRepository.save(outBoxMessage);
        } catch (RuntimeException exception) {
            minioService.removeFile(filePath);
            throw new FailedException("Не удалось сохранить outbox для файла: " + filePath, exception);
        }
    }



    public void convertFile(String filePath,String fileKey){
        log.debug("Передается файл {} на ковертацию",filePath);
        byte[] content = minioService.downloadFile(filePath);
        String nameWithOutUuid = withoutUuid(filePath);
        String type = tika.detect(content,filePath);
        byte[] result = convert(type,filePath,content,0);
        String newName = UUID.randomUUID() + Constants.STRING_SLASH + nameWithOutUuid;
        saveResult(result,newName,fileKey);
    }

    private byte[] convert(String type,String fileName,byte[] content,int depth){
        if (Constants.ZIP_TYPE.equals(type)) {
            return convertZip(fileName, content, depth);
        }
        return findConverter(type, fileName).convert(content);

    }

    private Converter findConverter(String type,String fileName){
        return converters.stream()
                .filter(s->s.supportsFile(type))
                .findFirst().orElseThrow(() -> new IllegalArgumentException(
                        "Конвертация не возможна для этого файла: " + fileName));
    }

    private byte[] convertZip(String filePath,byte[] content,int depth){
        if (depth >= Constants.MAX_ZIP_DEPTH) {
            throw new IllegalArgumentException("Слишком глубокая вложенность архивов: " + depth);
        }
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        Set<String> usedNames = new HashSet<>();
        int converted = 0;
        try(ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(content)); ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream)){
            ZipEntry zipEntry;
            while((zipEntry = zipInputStream.getNextEntry())!=null){
                String clearedName = cleanName(zipEntry.getName());
                String uniqueFileName = uniqueName(clearedName,usedNames);

                byte[] data = zipInputStream.readAllBytes();
                try{
                    String type = tika.detect(data,uniqueFileName);
                    byte[] result = convert(type,uniqueFileName,data,depth+1);
                    zipOutputStream.putNextEntry(new ZipEntry(uniqueFileName));
                    zipOutputStream.write(result);
                    zipOutputStream.closeEntry();
                    converted++;
                }
                catch (IllegalArgumentException | FailedException exception){
                    log.warn("Файл {} из архива пропущен {}",clearedName,exception.getMessage());
                }

            }
            if (converted == 0) {
                throw new IllegalArgumentException(
                        "В архиве " + filePath + " нет файлов, пригодных для конвертации");
            }
            zipOutputStream.finish();
        }
        catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать архив " + filePath, e);
        }
        return outputStream.toByteArray();
    }

}

