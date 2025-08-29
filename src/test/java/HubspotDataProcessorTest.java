import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.http.HttpEntity;
import org.apache.http.StatusLine;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class HubspotDataProcessorTest {

    private HubspotDataProcessor dataProcessor;
    
    @Mock
    private CloseableHttpClient mockWebClient;
    
    @Mock
    private CloseableHttpResponse mockResponse;
    
    @Mock
    private HttpEntity mockEntity;
    
    @Mock
    private StatusLine mockStatusLine;
    
    private ObjectMapper realObjectMapper = new ObjectMapper();
    
    @Before
    public void setUp() throws Exception {
        // Initialize mocks
        MockitoAnnotations.initMocks(this);
        
        // Set up common mock behavior
        when(mockResponse.getEntity()).thenReturn(mockEntity);
        when(mockResponse.getStatusLine()).thenReturn(mockStatusLine);
        when(mockStatusLine.getStatusCode()).thenReturn(200);
        when(mockWebClient.execute(any(HttpGet.class))).thenReturn(mockResponse);
        
        // Create a test instance with our mocked HTTP client
        dataProcessor = new HubspotDataProcessor("https://test-api.example.com") {
            @Override
            protected CloseableHttpClient createHttpClient(RequestConfig config) {
                return mockWebClient;
            }
        };
    }
    
    @Test
    public void testGetData() throws IOException {
        // Setup
        String expectedJson = "{\"id\":1,\"name\":\"Test\"}";
        ByteArrayInputStream inputStream = new ByteArrayInputStream(expectedJson.getBytes());
        when(mockEntity.getContent()).thenReturn(inputStream);
        when(mockEntity.isStreaming()).thenReturn(true);

        // Execute
        String result = dataProcessor.getData("users/1");

        // Verify
        ArgumentCaptor<HttpGet> requestCaptor = ArgumentCaptor.forClass(HttpGet.class);
        verify(mockWebClient).execute(requestCaptor.capture());

        HttpGet capturedRequest = requestCaptor.getValue();
        assertEquals("https://test-api.example.com/users/1", capturedRequest.getURI().toString());
        assertEquals("application/json", capturedRequest.getFirstHeader("Accept").getValue());

        // Verify result
        assertEquals(expectedJson, result);
    }

    @Test
    public void testGetJsonData() throws IOException {
        // Setup
        String jsonResponse = "{\"id\":1,\"name\":\"Test\",\"active\":true}";
        ByteArrayInputStream inputStream = new ByteArrayInputStream(jsonResponse.getBytes());
        when(mockEntity.getContent()).thenReturn(inputStream);
        when(mockEntity.isStreaming()).thenReturn(true);

        // Execute
        JsonNode result = dataProcessor.getJsonData("users/1");

        // Verify
        assertNotNull(result);
        assertEquals(1, result.get("id").asInt());
        assertEquals("Test", result.get("name").asText());
        assertTrue(result.get("active").asBoolean());
    }

    @Test
    public void testConvertToObject() throws IOException {
        // Setup
        String json = "{\"id\":1,\"name\":\"Test\"}";

        // Execute
        TestUser user = dataProcessor.convertToObject(json, TestUser.class);

        // Verify
        assertNotNull(user);
        assertEquals(1, user.getId());
        assertEquals("Test", user.getName());
    }

    @Test
    public void testConvertToList() throws IOException {
        // Setup
        String json = "[{\"id\":1,\"name\":\"User1\"},{\"id\":2,\"name\":\"User2\"}]";

        // Execute
        List<TestUser> users = dataProcessor.convertToList(json, new TypeReference<List<TestUser>>() {});

        // Verify
        assertNotNull(users);
        assertEquals(2, users.size());
        assertEquals(1, users.get(0).getId());
        assertEquals("User1", users.get(0).getName());
        assertEquals(2, users.get(1).getId());
        assertEquals("User2", users.get(1).getName());
    }

    @Test
    public void testConvertToMap() throws IOException {
        // Setup
        String json = "{\"id\":1,\"name\":\"Test\",\"details\":{\"age\":30,\"active\":true}}";

        // Execute
        Map<String, Object> result = dataProcessor.convertToMap(json);

        // Verify
        assertNotNull(result);
        assertEquals(1, result.get("id"));
        assertEquals("Test", result.get("name"));
        assertTrue(result.get("details") instanceof Map);
        
        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) result.get("details");
        assertEquals(30, details.get("age"));
        assertEquals(true, details.get("active"));
    }

    @Test
    public void testGetDataWithCustomHeaders() throws IOException {
        // Arrange
        String expectedJson = "{\"id\":1,\"name\":\"Test\"}";
        when(mockEntity.getContent()).thenReturn(new ByteArrayInputStream(expectedJson.getBytes()));
        
        Map<String, String> customHeaders = new HashMap<>();
        customHeaders.put("X-Custom-Header", "CustomValue");
        
        // Act
        String result = dataProcessor.getData("test/endpoint", customHeaders);
        
        // Assert
        assertEquals(expectedJson, result);
        
        // Verify HTTP request was made with custom headers
        ArgumentCaptor<HttpGet> requestCaptor = ArgumentCaptor.forClass(HttpGet.class);
        verify(mockWebClient).execute(requestCaptor.capture());
        HttpGet request = requestCaptor.getValue();
        assertEquals("CustomValue", request.getFirstHeader("X-Custom-Header").getValue());
    }
    
    @Test
    public void testClose() throws IOException {
        // Act
        dataProcessor.close();
        
        // Assert
        verify(mockWebClient).close();
    }
    
    @Test
    public void testCreateFullUrl() throws Exception {
        // Test with relative path
        String result1 = dataProcessor.createFullUrl("test/endpoint");
        assertEquals("https://test-api.example.com/test/endpoint", result1);
        
        // Test with path starting with slash
        String result2 = dataProcessor.createFullUrl("/test/endpoint");
        assertEquals("https://test-api.example.com/test/endpoint", result2);
        
        // Test with absolute URL
        String result3 = dataProcessor.createFullUrl("https://another-api.com/endpoint");
        assertEquals("https://another-api.com/endpoint", result3);
    }
    
    // Helper class for testing JSON conversion
    public static class TestObject {
        private int id;
        private String name;
        
        // Default constructor needed for Jackson
        public TestObject() {}
        
        public TestObject(int id, String name) {
            this.id = id;
            this.name = name;
        }
        
        public int getId() {
            return id;
        }
        
        public void setId(int id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
    
    // Helper class for JSON parsing tests
    public static class TestUser {
        private int id;
        private String name;
        
        public TestUser() {}
        
        public int getId() {
            return id;
        }
        
        public void setId(int id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
}
