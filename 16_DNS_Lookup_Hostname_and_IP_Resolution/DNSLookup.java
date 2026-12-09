import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Scanner;
import java.util.regex.Pattern;

public class DNSLookup {
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");
    private static final Pattern IPV6_CHARS_PATTERN = Pattern.compile("^[0-9a-fA-F:%.]+$");

    private static void resolveHostname(String host) {
        host = host.replaceFirst("(?i)^https?://", "");
        int slash = host.indexOf('/');
        if (slash != -1) {
            host = host.substring(0, slash);
        }
        int colon = host.indexOf(':');
        if (colon != -1 && host.indexOf(':', colon + 1) == -1) {
            host = host.substring(0, colon);
        }

        if (host.isEmpty()) {
            System.out.println("Error: Unable to resolve hostname.");
            return;
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            System.out.println("IP Addresses for " + host + ":");
            for (InetAddress addr : addresses) {
                if (addr instanceof Inet4Address) {
                    System.out.println("IPv4: " + addr.getHostAddress());
                } else if (addr instanceof Inet6Address) {
                    System.out.println("IPv6: " + addr.getHostAddress());
                }
            }
        } catch (UnknownHostException e) {
            System.out.println("Error: Unable to resolve hostname.");
        }
    }

    private static boolean isValidIp(String ip) {
        if (IPV4_PATTERN.matcher(ip).matches()) {
            return true;
        }
        if (ip.contains(":") && IPV6_CHARS_PATTERN.matcher(ip).matches()) {
            try {
                return InetAddress.getByName(ip) instanceof Inet6Address;
            } catch (UnknownHostException e) {
                return false;
            }
        }
        return false;
    }

    private static void resolveIP(String ip) {
        if (!isValidIp(ip)) {
            System.out.println("Error: Invalid IP address format.");
            return;
        }

        try {
            InetAddress addr = InetAddress.getByName(ip);
            String hostName = addr.getCanonicalHostName();
            if (hostName.equals(addr.getHostAddress()) || hostName.equals(ip)) {
                System.out.println("Error: Hostname could not be found for given IP.");
            } else {
                System.out.println("Hostname: " + hostName);
            }
        } catch (UnknownHostException e) {
            System.out.println("Error: Hostname could not be found for given IP.");
        }
    }

    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            while (true) {
                System.out.println("1. Hostname to IP");
                System.out.println("2. IP to Hostname");
                System.out.println("3. Exit");
                System.out.print("Enter choice: ");
                if (!sc.hasNextLine()) {
                    break;
                }
                String choice = sc.nextLine().trim();

                if ("1".equals(choice)) {
                    System.out.print("Enter Hostname/URL: ");
                    if (!sc.hasNextLine()) {
                        break;
                    }
                    resolveHostname(sc.nextLine().trim());
                } else if ("2".equals(choice)) {
                    System.out.print("Enter IP Address: ");
                    if (!sc.hasNextLine()) {
                        break;
                    }
                    resolveIP(sc.nextLine().trim());
                } else if ("3".equals(choice)) {
                    break;
                } else {
                    System.out.println("Invalid choice.");
                }
            }
        }
    }
}
