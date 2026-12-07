package com.jhonju.ps3netsrv.app.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

import com.jhonju.ps3netsrv.app.PS3NetSrvApp;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

public class NetworkUtils {

  public static String getIPAddress(boolean useIPv4) throws Exception {
    String interfaceIp = findInterfaceIPAddress(useIPv4);
    if (interfaceIp != null) {
      return interfaceIp;
    }
    return "<NOT ABLE TO GET IP>";
  }

  public static boolean isConnectedToLocal() {
    return hasLocalTransport() || hasAnyUpInterfaceAddress();
  }

  private static String findInterfaceIPAddress(boolean useIPv4) {
    try {
      Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
      if (networkInterfaces == null) return null;

      while (networkInterfaces.hasMoreElements()) {
        NetworkInterface networkInterface = networkInterfaces.nextElement();
        if (!networkInterface.isUp() || networkInterface.isLoopback()) {
          continue;
        }
        for (InterfaceAddress address : networkInterface.getInterfaceAddresses()) {
          InetAddress inetAddress = address.getAddress();
          if (inetAddress == null || inetAddress.isLoopbackAddress()) {
            continue;
          }
          if (useIPv4 && inetAddress instanceof Inet4Address) {
            return inetAddress.getHostAddress();
          } else if (!useIPv4 && inetAddress instanceof Inet6Address) {
            return inetAddress.getHostAddress();
          }
        }
      }
    } catch (SocketException ignored) {
    }
    return null;
  }

  private static boolean hasAnyUpInterfaceAddress() {
    return findInterfaceIPAddress(true) != null || findInterfaceIPAddress(false) != null;
  }

  /**
   * Returns true if the device has an active Ethernet or Wi-Fi connection.
   * Uses NetworkCapabilities on API 23+ so Ethernet is detected correctly
   * without needing Wi-Fi to be enabled first.
   */
  @SuppressWarnings("deprecation")
  private static boolean hasLocalTransport() {
    Context appContext = PS3NetSrvApp.getAppContext();
    if (appContext == null) return false;
    ConnectivityManager cm = (ConnectivityManager) appContext.getApplicationContext()
        .getSystemService(Context.CONNECTIVITY_SERVICE);
    if (cm == null) return false;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      Network active = cm.getActiveNetwork();
      if (active == null) return false;
      NetworkCapabilities caps = cm.getNetworkCapabilities(active);
      return caps != null && (
          caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
          caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
      );
    } else {
      // Legacy fallback for Android 5.x and below.
      NetworkInfo eth = cm.getNetworkInfo(ConnectivityManager.TYPE_ETHERNET);
      if (eth != null && eth.isConnected()) return true;
      NetworkInfo wifi = cm.getNetworkInfo(ConnectivityManager.TYPE_WIFI);
      return wifi != null && wifi.isConnected();
    }
  }
}
