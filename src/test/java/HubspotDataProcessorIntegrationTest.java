import static org.junit.Assert.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Integration tests for HubspotDataProcessor
 * These tests make actual HTTP requests to the JSONPlaceholder API
 */
public class HubspotDataProcessorIntegrationTest {

    private HubspotDataProcessor dataProcessor;
    private static final String TEST_API = "https://jsonplaceholder.typicode.com";

    @Before
    public void setUp() {
        // Create a real instance of the processor with the test API
        dataProcessor = new HubspotDataProcessor(TEST_API);
    }

    @After
    public void tearDown() throws IOException {
        // Close the processor to release resources
        if (dataProcessor != null) {
            dataProcessor.close();
        }
    }

    @Test
    public void testGetData() throws IOException {
        // Make a real HTTP request to get a post
        String response = dataProcessor.getData("/posts/1");
        
        // Verify the response is not null or empty
        assertNotNull(response);
        assertTrue(response.length() > 0);
        assertTrue(response.contains("\"id\":"));
        assertTrue(response.contains("\"title\":"));
        assertTrue(response.contains("\"body\":"));
    }

    @Test
    public void testGetDataWithCustomHeaders() throws IOException {
        // Add a custom header
        Map<String, String> customHeaders = new HashMap<>();
        customHeaders.put("X-Test-Header", "TestValue");
        
        // Make a real HTTP request with custom headers
        String response = dataProcessor.getData("/posts/1", customHeaders);
        
        // Verify the response is not null or empty
        assertNotNull(response);
        assertTrue(response.length() > 0);
        assertTrue(response.contains("\"id\":"));
    }

    @Test
    public void testGetJsonData() throws IOException {
        // Make a real HTTP request to get a post as JsonNode
        JsonNode post = dataProcessor.getJsonData("/posts/1");
        
        // Verify the response structure
        assertNotNull(post);
        assertTrue(post.has("id"));
        assertTrue(post.has("title"));
        assertTrue(post.has("body"));
        assertTrue(post.has("userId"));
        
        // Verify data types
        assertTrue(post.get("id").isInt());
        assertTrue(post.get("title").isTextual());
        assertTrue(post.get("body").isTextual());
        assertTrue(post.get("userId").isInt());
    }

    @Test
    public void testGetAllPosts() throws IOException {
        // Make a real HTTP request to get all posts
        String postsJson = dataProcessor.getData("/posts");
        
        // Convert to a list of maps
        List<Map<String, Object>> posts = dataProcessor.convertToList(
                postsJson, new TypeReference<List<Map<String, Object>>>() {});
        
        // Verify we got multiple posts
        assertNotNull(posts);
        assertTrue(posts.size() > 0);
        
        // Check the structure of the first post
        Map<String, Object> firstPost = posts.get(0);
        assertTrue(firstPost.containsKey("id"));
        assertTrue(firstPost.containsKey("title"));
        assertTrue(firstPost.containsKey("body"));
        assertTrue(firstPost.containsKey("userId"));
    }

    @Test
    public void testGetComments() throws IOException {
        // Make a real HTTP request to get comments for a post
        String commentsJson = dataProcessor.getData("/posts/1/comments");
        
        // Convert to a list of maps
        List<Map<String, Object>> comments = dataProcessor.convertToList(
                commentsJson, new TypeReference<List<Map<String, Object>>>() {});
        
        // Verify we got comments
        assertNotNull(comments);
        assertTrue(comments.size() > 0);
        
        // Check the structure of the first comment
        Map<String, Object> firstComment = comments.get(0);
        assertTrue(firstComment.containsKey("id"));
        assertTrue(firstComment.containsKey("name"));
        assertTrue(firstComment.containsKey("email"));
        assertTrue(firstComment.containsKey("body"));
        assertTrue(firstComment.containsKey("postId"));
    }

    @Test
    public void testConvertToObject() throws IOException {
        // Get a post as JSON string
        String postJson = dataProcessor.getData("/posts/1");
        
        // Convert to a Post object
        Post post = dataProcessor.convertToObject(postJson, Post.class);
        
        // Verify the object
        assertNotNull(post);
        assertEquals(1, post.getId());
        assertNotNull(post.getTitle());
        assertNotNull(post.getBody());
        assertTrue(post.getUserId() > 0);
    }

    // Helper class for JSON conversion tests
    public static class Post {
        private int id;
        private String title;
        private String body;
        private int userId;
        
        // Default constructor needed for Jackson
        public Post() {}
        
        public int getId() {
            return id;
        }
        
        public void setId(int id) {
            this.id = id;
        }
        
        public String getTitle() {
            return title;
        }
        
        public void setTitle(String title) {
            this.title = title;
        }
        
        public String getBody() {
            return body;
        }
        
        public void setBody(String body) {
            this.body = body;
        }
        
        public int getUserId() {
            return userId;
        }
        
        public void setUserId(int userId) {
            this.userId = userId;
        }
    }
}
