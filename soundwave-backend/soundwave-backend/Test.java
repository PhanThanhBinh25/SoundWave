import java.net.*;
import java.io.*;
public class Test {
    public static void main(String[] args) throws Exception {
        URL url = new URL("http://localhost:8081/api/auth/login");
        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        con.setRequestMethod("POST");
        con.setRequestProperty("Content-Type", "application/json");
        con.setDoOutput(true);
        con.getOutputStream().write("{\"username\":\"testuser_pl\",\"password\":\"password123\"}".getBytes());
        BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
        String res = in.readLine();
        String token = res.split("\"token\":\"")[1].split("\"")[0];
        
        URL url2 = new URL("http://localhost:8081/api/playlists");
        HttpURLConnection con2 = (HttpURLConnection) url2.openConnection();
        con2.setRequestProperty("Authorization", "Bearer " + token);
        BufferedReader in2 = new BufferedReader(new InputStreamReader(con2.getInputStream()));
        System.out.println(in2.readLine());
    }
}
