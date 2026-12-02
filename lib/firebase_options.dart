import 'package:firebase_core/firebase_core.dart' show FirebaseOptions;
import 'package:flutter/foundation.dart'
    show defaultTargetPlatform, kIsWeb, TargetPlatform;

class DefaultFirebaseOptions {
  static FirebaseOptions get currentPlatform {
    if (kIsWeb) {
      return web;
    }
    switch (defaultTargetPlatform) {
      case TargetPlatform.android:
        return android;
      default:
        throw UnsupportedError(
          'DefaultFirebaseOptions are not supported for this platform.',
        );
    }
  }

  static const FirebaseOptions web = FirebaseOptions(
    apiKey: 'AIzaSyDi-0HBwv-d6JDMvCp4cHOKhIe2iruXKKI',
    appId: '1:543153933793:web:e599dcb682d6eb76ba56a0',
    messagingSenderId: '543153933793',
    projectId: 'gen-lang-client-0468044986',
    authDomain: 'gen-lang-client-0468044986.firebaseapp.com',
    storageBucket: 'gen-lang-client-0468044986.firebasestorage.app',
  );

  static const FirebaseOptions android = FirebaseOptions(
    apiKey: 'AIzaSyB0KEA0paBRrdrcGBllTaX7Dn5jd7Fzrcw',
    appId: '1:543153933793:android:ea6b0d7e29243f7bba56a0',
    messagingSenderId: '543153933793',
    projectId: 'gen-lang-client-0468044986',
    storageBucket: 'gen-lang-client-0468044986.firebasestorage.app',
  );
}
