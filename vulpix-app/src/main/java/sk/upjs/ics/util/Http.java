package sk.upjs.ics.util;

import java.net.http.HttpClient;

@Singleton
public class Http {
  private HttpClient client = HttpClient.newHttpClient();
  private String accessToken;



  public <T> T post() {

  }

}
