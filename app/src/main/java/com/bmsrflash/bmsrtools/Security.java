package com.bmsrflash.bmsrtools;

import android.util.Base64;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;

/** Checks that purchase data was signed by Google Play. */
final class Security {
    static boolean verify(String base64Key, String data, String signature) {
        if (base64Key.isEmpty()) return true; // add your key before release
        try {
            PublicKey key = KeyFactory.getInstance("RSA").generatePublic(
                    new X509EncodedKeySpec(Base64.decode(base64Key, Base64.DEFAULT)));
            Signature s = Signature.getInstance("SHA1withRSA");
            s.initVerify(key);
            s.update(data.getBytes("UTF-8"));
            return s.verify(Base64.decode(signature, Base64.DEFAULT));
        } catch (Exception e) {
            return false;
        }
    }
}
