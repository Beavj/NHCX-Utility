package nhcx.utility.crypto_utility.model;

import java.util.Map;

import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
public class EncryptResponse {
    private String encryptedPayload;
    private String correlationID;
    private Map<String, Object> headers;
    private String timestamp;
    private String senderCode;
    private String recipientCode;
}
