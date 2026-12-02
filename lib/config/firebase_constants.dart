import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_core/firebase_core.dart';

const String kFirestoreDatabaseId =
    'ai-studio-android-doctorap-a384b20a-e481-4829-940e-f814a4aa418d';

const String kWebOAuthClientId =
    '543153933793-c19h8pvbrcs7v7383hp9867d4n413hri.apps.googleusercontent.com';

FirebaseFirestore getAppFirestore() {
  return FirebaseFirestore.instanceFor(
    app: Firebase.app(),
    databaseId: kFirestoreDatabaseId,
  );
}
