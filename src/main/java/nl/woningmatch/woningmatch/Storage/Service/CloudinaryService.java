package nl.woningmatch.woningmatch.Storage.Service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import nl.woningmatch.woningmatch.Storage.Model.UploadedImage;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public UploadedImage uploadImage(
            MultipartFile file,
            String folder
    ) {

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "resource_type", "image",
                            "allowed_formats",
                            new String[]{"jpg", "jpeg", "png", "webp"}
                    )
            );

            return new UploadedImage(
                    (String) result.get("secure_url"),
                    (String) result.get("public_id")
            );

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Afbeelding uploaden is mislukt",
                    e
            );
        }
    }

    public void deleteImage(String publicId) {

        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "invalidate", true
                    )
            );

            Object status = result.get("result");

            if (!"ok".equals(status)
                    && !"not found".equals(status)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Afbeelding verwijderen is mislukt"
                );
            }

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Afbeelding verwijderen is mislukt",
                    e
            );
        }
    }
}