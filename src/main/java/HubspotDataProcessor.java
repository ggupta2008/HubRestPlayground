import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class HubspotDataProcessor {

    private static final String DEFAULT_TEST_ENDPOINT = "https://jsonplaceholder.typicode.com";
    
    private ObjectMapper jsonTool;         
    private CloseableHttpClient webClient; 
    private String baseUrl;                
    private Map<String, String> headers;   
    private int connectTimeout;            
    private int readTimeout;               
    
    public HubspotDataProcessor() {
        this(DEFAULT_TEST_ENDPOINT);
    }
    
    public HubspotDataProcessor(String baseUrl) {
        this.jsonTool = new ObjectMapper();
        this.baseUrl = baseUrl;
        this.headers = new HashMap<>();
        this.connectTimeout = 5000; 
        this.readTimeout = 30000;   
        
        headers.put("Accept", "application/json");
        
        RequestConfig config = RequestConfig.custom()
                .setConnectTimeout(connectTimeout)
                .setSocketTimeout(readTimeout)
                .build();
        
        this.webClient = createHttpClient(config);
    }
    
    protected CloseableHttpClient createHttpClient(RequestConfig config) {
        return HttpClientBuilder.create()
                .setDefaultRequestConfig(config)
                .build();
    }
    
    public String getData(String path) throws IOException {
        return getData(path, Collections.emptyMap());
    }
    
    public String getData(String path, Map<String, String> customHeaders) throws IOException {
        String url = createFullUrl(path);
        
        HttpGet request = new HttpGet(url);
        
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }
        
        for (Map.Entry<String, String> header : customHeaders.entrySet()) {
            request.addHeader(header.getKey(), header.getValue());
        }
        
        CloseableHttpResponse response = null;
        try {
            response = webClient.execute(request);
            
            HttpEntity entity = response.getEntity();
            if (entity != null) {
                return EntityUtils.toString(entity);
            }
            return null;
        } finally {
            if (response != null) {
                response.close();
            }
        }
    }
    
    protected String createFullUrl(String path) {
        if (path.startsWith("http")) {
            return path;
        }
        
        if (path.startsWith("/")) {
            return baseUrl + path;
        } else {
            return baseUrl + "/" + path;
        }
    }
    
    public JsonNode getJsonData(String path) throws IOException {
        String responseBody = getData(path);
        if (responseBody != null) {
            return jsonTool.readTree(responseBody);
        }
        return null;
    }
    
    public <T> T convertToObject(String json, Class<T> valueType) throws IOException {
        return jsonTool.readValue(json, valueType);
    }
    
    public <T> List<T> convertToList(String json, TypeReference<List<T>> valueTypeRef) throws IOException {
        return jsonTool.readValue(json, valueTypeRef);
    }
    
    public Map<String, Object> convertToMap(String json) throws IOException {
        return jsonTool.readValue(json, new TypeReference<Map<String, Object>>() {});
    }
    
    public void close() throws IOException {
        if (webClient != null) {
            webClient.close();
        }
    }
    
    public static void testJsonPlaceholder() {
        try {
            HubspotDataProcessor processor = new HubspotDataProcessor();
            
            JsonNode post = processor.getJsonData("posts/1");
            System.out.println("Post title: " + post.get("title").asText());
            System.out.println("Post body: " + post.get("body").asText());
            System.out.println();
            
            String postsJson = processor.getData("posts");
            List<Map<String, Object>> posts = processor.convertToList(postsJson, 
                    new TypeReference<List<Map<String, Object>>>() {});
            
            System.out.println("Total posts: " + posts.size());
            
            posts.stream().forEach(p ->
                System.out.println("- " + p.get("title")));
            
            processor.close();
                
        } catch (IOException e) {
            System.out.println("Oops! Something went wrong: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        System.out.println("Starting our HTTP client test...");
        System.out.println("--------------------------------");
        testJsonPlaceholder();
        System.out.println("--------------------------------");
        System.out.println("Test completed!");
    }
}
