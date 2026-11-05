package com.oreki5.keionbu.services;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.Calendar;
import java.util.Date;

import javax.management.InvalidAttributeValueException;
import org.springframework.http.HttpStatus;

import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.oreki5.keionbu.dbEntities.FileMetaData;
import com.oreki5.keionbu.repositories.AssignmentsRepo;
import com.oreki5.keionbu.repositories.FileMetaDataRepo;
import com.oreki5.keionbu.repositories.LessonsRepo;
import com.oreki5.keionbu.utils.StorageDirEnum;

import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

@Service
public class FileManagementService {
    @Autowired
    private FileMetaDataRepo metadataRepo;

    @Autowired
    private LessonsRepo lessonsRepo;

    @Autowired
    private AssignmentsRepo assignmentsRepo;

    @Autowired
    private S3Service s3Service;

    // private final String STORAGE_DIR = "C:\\Users\\adity\\Desktop\\Oreki\\CS
    // Related Projects\\StorageDirForProjects\\keionbu";
    private final List<String> allowedExtensionsForLesson = Arrays.asList("png",
            "jpeg", "jpg", "pdf");
    private final List<String> allowedExtensionsForSubmission = Arrays.asList("mp3", "flac", "aac");

    @Transactional
    public FileMetaData uploadFile(MultipartFile file, StorageDirEnum subDir, String userId)
            throws InvalidAttributeValueException, IOException, IllegalArgumentException {
        if (file == null) {
            return null;
        }

        if (subDir == StorageDirEnum.LESSON &&
                !allowedExtensionsForLesson.contains(getFileExtension(file.getOriginalFilename()))) {
            throw new IllegalArgumentException("This file type is allowed for lessons");
        }

        if (subDir == StorageDirEnum.SUBMISSION &&
                !allowedExtensionsForSubmission.contains(getFileExtension(file.getOriginalFilename()))) {
            throw new IllegalArgumentException("This file type is allowed for submission");
        }

        String storingName = subDir.getPath() + File.separator + UUID.randomUUID().toString() + "."
                + getFileExtension(file.getOriginalFilename());

        // String storingName = UUID.randomUUID().toString();
        // var fileToUpload = new File(STORAGE_DIR + subDir.getPath() + File.separator +
        // storingName + "."
        // + getFileExtension(file.getOriginalFilename()));

        // String f = fileToUpload.getAbsoluteFile().toString();
        // String f2 = Paths.get(STORAGE_DIR + subDir.getPath()).toString();
        // boolean b = f.startsWith(f2);
        // if (!fileToUpload.getAbsoluteFile().toString()
        // .startsWith(Paths.get(STORAGE_DIR + subDir.getPath()).toString())) {
        // throw new InvalidAttributeValueException("Invalid file name");

        // }

        // Files.copy(file.getInputStream(), fileToUpload.toPath(),
        // StandardCopyOption.REPLACE_EXISTING);

        FileMetaData metadata = new FileMetaData(storingName, file.getOriginalFilename(), userId,
                getFileExtension(file.getOriginalFilename()), file.getSize(), Instant.now(), ObjectId.get());

        s3Service.uploadFile(file, metadata);

        return metadataRepo.save(metadata);
    }

    public String downloadFile(FileMetaData metadata) throws FileNotFoundException {

        return s3Service.downloadFile(metadata);

    }

    public void deleteFile(FileMetaData metadata) {
        metadataRepo.deleteById(metadata.id());
    }

    public String getFileExtension(String filename) {

        return filename.lastIndexOf('.') == -1 ? "" : filename.substring(filename.lastIndexOf('.') + 1);

    }

    public ResponseEntity<String> getAssignmentLessonFile(String id) throws FileNotFoundException {
        FileMetaData metaData = assignmentsRepo.findById(id).orElseThrow().getLesson().getLessonFile();
        String fileBody = downloadFile(metaData);

        return new ResponseEntity<>(fileBody, HttpStatus.OK);
        // byte[] fileBody = downloadFile(metaData);
        // return ResponseEntity.ok()
        // .header(HttpHeaders.CONTENT_DISPOSITION, "attachement; filename=\"" +
        // metaData.originalName() + "\"")
        // .body(fileBody);

    }

    public ResponseEntity<String> getSubmmissionFile(String id) throws FileNotFoundException {

        FileMetaData metaData = assignmentsRepo.findById(id).orElseThrow().getSubmission();
        // byte[] fileBody = downloadFile(metaData);
        String fileBody = downloadFile(metaData);
        // return ResponseEntity.ok()
        // .header(HttpHeaders.CONTENT_DISPOSITION, "attachement; filename=\"" +
        // metaData.originalName() + "\"")
        // .body(fileBody);
        return new ResponseEntity<>(fileBody, HttpStatus.OK);
    }

}
