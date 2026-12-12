package android.security;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class NetworkSecurityPolicy {

  private static final NetworkSecurityPolicy INSTANCE = new NetworkSecurityPolicy();
  private static final Set<String> DENIED_HOSTS = Collections.synchronizedSet(new HashSet<>());

  private NetworkSecurityPolicy() {}

  public static NetworkSecurityPolicy getInstance() {
    return INSTANCE;
  }

  public static void denyCleartextTo(String hostname) {
    DENIED_HOSTS.add(hostname);
  }

  public static void permitAllCleartext() {
    DENIED_HOSTS.clear();
  }

  public boolean isCleartextTrafficPermitted(String hostname) {
    return !DENIED_HOSTS.contains(hostname);
  }
}
