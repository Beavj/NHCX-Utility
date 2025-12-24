package nhcx.utility.crypto_utility.service;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import nhcx.utility.crypto_utility.model.DecryptResponse;
import nhcx.utility.crypto_utility.model.EncryptRequest;
import nhcx.utility.crypto_utility.model.EncryptResponse;

@Component
@PropertySource("classpath:application.properties")
public class ProcessRequest {
    
    private static final Logger logger = LoggerFactory.getLogger(ProcessRequest.class);
    
    private static final String RESOURCE_INSURANCE_PLAN_REQUEST = "InsurancePlanRequest";
    private static final String RESOURCE_INSURANCE_PLAN_RESPONSE = "InsurancePlanResponse";
    private static final String RESOURCE_PRE_AUTH = "PreAuthProvider";
    private static final String RESOURCE_CLAIM = "ClaimSettleProvider";
    private static final String RESOURCE_CLAIM_RESPONSE = "ClaimResponse";
    private static final String RESOURCE_COVERAGE_ELIGIBILITY = "CoverageEligibilityRequest";

    private static final String HEADER_ALG = "alg";
    private static final String HEADER_ENC = "enc";
    private static final String HEADER_API_CALL_ID = "x-hcx-api_call_id";
    private static final String HEADER_WORKFLOW_ID = "x-hcx-workflow_id";
    private static final String HEADER_REQUEST_ID = "x-hcx-request_id";
    private static final String HEADER_STATUS = "x-hcx-status";
    private static final String HEADER_TIMESTAMP = "x-hcx-timestamp";
    private static final String HEADER_SENDER_CODE = "x-hcx-sender_code";
    private static final String HEADER_RECIPIENT_CODE = "x-hcx-recipient_code";
    private static final String HEADER_CORRELATION_ID = "x-hcx-correlation_id";
    
    private static final String STATUS_REQUEST_INITIATED = "request.initiated";
    private static final String STATUS_RESPONSE_COMPLETE = "response.complete";
    
    private static final String SAMPLE_FILES_BASE_PATH = "src/main/java/nhcx/utility/crypto_utility/sample/";

    @Autowired
    KeyProcessor keyProcessor;
    @Autowired
    Session session;
    @Autowired
    EncryptResponse encryptResponse;

    DecryptResponse decryptResponse;

    @Value("classpath:private_key.pem")
    private Resource privateKeyResource;

    public DecryptResponse decryptRequest(String encryptedObject) {

        try {

            if (!privateKeyResource.exists()) {
                throw new RuntimeException("Private key file not found in resources folder");
            }

            PrivateKey privateKey = keyProcessor
                    .getRSAPrivateKeyFromPem(privateKeyResource.getFile().toPath().toString());

            decryptResponse = keyProcessor.decryptRequest(privateKey, encryptedObject);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return decryptResponse;
    }

    public EncryptResponse encryptRequest(EncryptRequest request) {
        String encryptedObject = "";
        String sender_code = request.getSender();
        String recipient_code = request.getReceiver();
        ZonedDateTime now = ZonedDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ");
        String timestamp = now.format(formatter);
        
        String correlationId = (request.getCorrelationId() != null && !request.getCorrelationId().isEmpty())
            ? request.getCorrelationId()
            : UUID.randomUUID().toString();
            
        String apiCallId = (request.getApiCallId() != null && !request.getApiCallId().isEmpty())
            ? request.getApiCallId()
            : UUID.randomUUID().toString();
            
        String workflowId = (request.getWorkflowId() != null && !request.getWorkflowId().isEmpty())
            ? request.getWorkflowId()
            : UUID.randomUUID().toString();
            
        String requestId = (request.getRequestId() != null && !request.getRequestId().isEmpty())
            ? request.getRequestId()
            : UUID.randomUUID().toString();

        try {
            String payload = request.getPayload();
            if (payload == null || payload.trim().isEmpty()) {
                if ("InsurancePlanRequest".equals(request.getResourceType())) {
                    payload = new String(
                            Files.readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/InsurancePlanRequest.txt")));
                } else if ("PreAuthProvider".equals(request.getResourceType())) {
                    payload = new String(
                            Files.readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/PreAuth.txt")));
                } else if ("ClaimSettleProvider".equals(request.getResourceType())) {
                    payload = new String(
                            Files.readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/Claim.txt")));
                } else if ("CoverageEligibilityRequest".equals(request.getResourceType())) {
                    payload = new String(Files
                            .readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/CoverageRequest.txt")));
                } else if ("InsurancePlanResponse".equals(request.getResourceType())) {
                    payload = new String(Files
                            .readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/InsurancePlanResponse.txt")));
                } else if ("CoverageEligibilityResponse".equals(request.getResourceType())) {
                    payload = new String(Files
                            .readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/CoverageResponse.txt")));
                } else if ("ClaimResponse".equals(request.getResourceType())) {
                    payload = new String(Files
                            .readAllBytes(Paths
                                    .get("src/main/java/nhcx/utility/crypto_utility/sample/ClaimResponse.txt")));
                }else {
                    throw new IllegalArgumentException("Either provide a payload or specify a valid resource type");
                }
            }

            String status = "request.initiated";

            if ("InsurancePlanResponse".equals(request.getResourceType()) || 
                "CoverageEligibilityResponse".equals(request.getResourceType()) ||
                "ClaimResponse".equals(request.getResourceType())) {
                status = "response.complete";
            }

            Map<String, Object> headers = new HashMap<>();
            headers.put("alg", "RSA-OAEP-256");
            headers.put("enc", "A256GCM");
            headers.put("x-hcx-api_call_id", apiCallId);
            headers.put("x-hcx-workflow_id", workflowId);
            headers.put("x-hcx-request_id", requestId);
            headers.put("x-hcx-status", status);
            headers.put("x-hcx-timestamp", timestamp);
            headers.put("x-hcx-sender_code", sender_code);
            headers.put("x-hcx-recipient_code", recipient_code);
            headers.put("x-hcx-correlation_id", correlationId);

            PublicKey publicKey = session.fetchCertificates(recipient_code);
            encryptedObject = keyProcessor.encryptRequest(publicKey, payload, headers);
            System.out.println("Encrypted Payload: " + encryptedObject);
            System.out.println("Correlation ID: " + workflowId);

            System.out.println("Encrypted Payload: " + sender_code);
            System.out.println("Correlation ID: " + recipient_code);


            encryptResponse.setCorrelationID(correlationId);
            encryptResponse.setEncryptedPayload(encryptedObject);
            encryptResponse.setHeaders(headers);
            encryptResponse.setTimestamp(timestamp);
            encryptResponse.setSenderCode(sender_code);
            encryptResponse.setRecipientCode(recipient_code);

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Error during encryption: " + e.getMessage(), e);
        }

        return encryptResponse;
    }

}
