package net.k2;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.util.Base64;

public class ObjCrypt {

    private static final String key = "Truongvodich1234"; // 16 bytes
    private static final String algorithm = "AES";
    private static final SecretKey secretKey = new SecretKeySpec(key.getBytes(), algorithm);

    private static Cipher cipher;

    static {
        try {
            cipher = Cipher.getInstance(algorithm);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static final char[] keyXOR = key.toCharArray();

    public static String encryptAES(Serializable object) {
        try {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            SealedObject sealedObject = new SealedObject(object, cipher);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CipherOutputStream cos = new CipherOutputStream(baos, cipher);
            ObjectOutputStream oos = new ObjectOutputStream(cos);
            oos.writeObject(sealedObject);
            oos.close();
            return base64Encode(baos.toByteArray());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static Object decryptAES(String s) {
        try {
            byte[] bytes = base64Decode(s);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
            CipherInputStream cis = new CipherInputStream(bais, cipher);
            ObjectInputStream ois = new ObjectInputStream(cis);
            SealedObject sealedObject = (SealedObject) ois.readObject();
            return sealedObject.getObject(cipher);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static String encryptXOR(Serializable object) {
        byte[] bytes = toBytes(object);
        assert bytes != null;
        return base64Encode(xor(bytes)).replaceAll("//", "__");
        // base64 uses 64 characters: A-Za-z0-9 (62) and two symbols, commonly '/' and '+'.
        // (As well as a third symbol, '=', used at the end to handle padding.)
        // That would work in a URI, most of the time, except
        // if you happened to have a base64 encoding with two '/' next to each other.
        // A common fix for using base64 in URIs involves substituting a different pair of symbols instead of '/' and '+'.
    }

    public static Object decryptXOR(String s) {
        byte[] bytes = base64Decode(s.replaceAll("__", "//"));
        return fromBytes(xor(bytes));
    }

    private static byte[] toBytes(Object object) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ObjectOutput oo = new ObjectOutputStream(baos)) {
            oo.writeObject(object);
            return baos.toByteArray();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static Object fromBytes(byte[] bytes) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             ObjectInput oi = new ObjectInputStream(bais)) {
            return oi.readObject();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String base64Encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static byte[] base64Decode(String s) {
        return Base64.getDecoder().decode(s);
    }

    private static byte[] xor(byte[] bytes) {
        byte[] output = new byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            output[i] = (byte) (bytes[i] ^ keyXOR[i % keyXOR.length]);
        }
        return output;
    }
}
