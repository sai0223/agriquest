package com.agriquest.agriquest_backend.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.agriquest.agriquest_backend.exception.BadRequestException;

class FarmImageTests {
    @Test void rejectsFalseMimeTruncationOversizeAndRemoteInputs() throws Exception {
        var buffer=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(150,120,BufferedImage.TYPE_INT_RGB),"jpeg",buffer);
        var image="data:image/jpeg;base64,"+Base64.getEncoder().encodeToString(buffer.toByteArray());
        assertNotNull(FarmImage.validate(image,2097152,1440));
        for (String invalid : new String[]{image.replace("jpeg","png"),image.substring(0,image.length()-4),
                "https://example.test/photo.jpg","data:image/svg+xml;base64,AA=="})
            assertThrows(BadRequestException.class,()->FarmImage.validate(invalid,2097152,1440));
        assertThrows(BadRequestException.class,()->FarmImage.validate(image,200,1440));
        assertThrows(BadRequestException.class,()->FarmImage.validate(image,2097152,128));
    }
    @Test void boundsSubmissionsAcrossUsersAndRejectsDuplicates() {
        var quota=new VisionQuota();
        for (int i=0;i<3;i++) assertTrue(quota.reserve(1,"capture"+i));
        assertFalse(quota.reserve(1,"another"));
        assertTrue(quota.reserve(2,"capture"));
        assertFalse(quota.reserve(2,"capture"));
        for (int i=3;i<11;i++) assertTrue(quota.reserve(i,"capture"));
        assertFalse(quota.reserve(12,"capture"));
    }
}
