import 'dart:developer' as developer;

import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/foundation.dart';
import 'package:google_sign_in/google_sign_in.dart';

import '../config/firebase_constants.dart';
import '../models/models.dart';
import '../utils/firestore_error_handler.dart';

class AuthCancelledException implements Exception {
  const AuthCancelledException();
}

class AuthRepository {
  AuthRepository({
    FirebaseFirestore? db,
    FirebaseAuth? auth,
  })  : _db = db ?? getAppFirestore(),
        _auth = auth ?? FirebaseAuth.instance;

  final FirebaseFirestore _db;
  final FirebaseAuth _auth;

  static bool _googleInitialized = false;

  User? get currentUser => _auth.currentUser;

  Stream<User?> authStateChanges() => _auth.authStateChanges();

  Future<void> _ensureGoogleInitialized() async {
    if (_googleInitialized || kIsWeb) return;
    await GoogleSignIn.instance.initialize(
      serverClientId: kWebOAuthClientId,
    );
    _googleInitialized = true;
  }

  Future<void> attemptAutoSignIn() async {
    if (_auth.currentUser != null || kIsWeb) return;
    try {
      await _ensureGoogleInitialized();
      final attempt = GoogleSignIn.instance.attemptLightweightAuthentication();
      if (attempt == null) return;
      final account = await attempt;
      if (account == null) return;
      final idToken = account.authentication.idToken;
      if (idToken == null || idToken.isEmpty) return;
      await _auth.signInWithCredential(
        GoogleAuthProvider.credential(idToken: idToken),
      );
    } catch (_) {
      // Unauthenticated at startup is expected when no credential is cached.
    }
  }

  Future<void> signInWithGoogle() async {
    if (kIsWeb) {
      try {
        final provider = GoogleAuthProvider()
          ..setCustomParameters({'prompt': 'select_account'});
        await _auth.signInWithPopup(provider);
      } on FirebaseAuthException catch (e) {
        if (e.code == 'popup-closed-by-user' ||
            e.code == 'cancelled-popup-request') {
          throw const AuthCancelledException();
        }
        rethrow;
      }
      return;
    }

    await _ensureGoogleInitialized();
    try {
      final account = await GoogleSignIn.instance.authenticate();
      final idToken = account.authentication.idToken;
      if (idToken == null || idToken.isEmpty) {
        throw AppException('Unexpected credential type.');
      }
      await _auth.signInWithCredential(
        GoogleAuthProvider.credential(idToken: idToken),
      );
    } on GoogleSignInException catch (e) {
      if (e.code == GoogleSignInExceptionCode.canceled ||
          e.code == GoogleSignInExceptionCode.interrupted) {
        developer.log(
          'Google Sign-In cancelled or dismissed: ${e.description}',
          name: 'Auth',
        );
        throw const AuthCancelledException();
      }
      rethrow;
    }
  }

  Future<UserModel> loadOrCreateProfile(User user) async {
    final uid = user.uid;
    final userDocPath = 'users/$uid';
    try {
      final email = (user.email ?? '').trim();
      final rawDisplay = user.displayName?.trim();
      final fallbackName = email.split('@').first.trim();
      final displayName = (rawDisplay != null && rawDisplay.isNotEmpty)
          ? rawDisplay
          : (fallbackName.isNotEmpty ? fallbackName : 'Patient');

      final isSupervisor =
          UserModel.isSupervisorEmail(email) && user.emailVerified;

      // Admin status comes exclusively from supervisor email or supervisor-managed /admins/{uid}
      DocumentSnapshot<Map<String, dynamic>>? adminSnapshot;
      if (!isSupervisor) {
        try {
          adminSnapshot = await _db.collection('admins').doc(uid).get();
        } catch (_) {
          adminSnapshot = null;
        }
      }

      final isAdminRole = isSupervisor || (adminSnapshot?.exists == true);
      final resolvedRole = isSupervisor
          ? 'supervisor'
          : (isAdminRole ? 'admin' : 'user');

      final userRef = _db.collection('users').doc(uid);
      final snapshot = await userRef.get();

      if (!snapshot.exists) {
        final safeEmail = email.isNotEmpty ? email : '$uid@users.local';
        // Always write role = "user" on client profile creation; privileges derive from supervisor or /admins/{uid}
        final payload = <String, dynamic>{
          'userId': uid,
          'name': _truncate(displayName, 100),
          'email': _truncate(safeEmail, 200),
          'role': 'user',
          'online': true,
          'lastLogin': FieldValue.serverTimestamp(),
          'createdAt': FieldValue.serverTimestamp(),
          'updatedAt': FieldValue.serverTimestamp(),
        };
        await userRef.set(payload);

        final fresh = await userRef.get();
        final model = fresh.exists
            ? UserModel.fromFirestore(fresh)
            : UserModel(
                id: uid,
                userId: uid,
                name: displayName,
                email: safeEmail,
                role: resolvedRole,
                online: true,
              );
        return model.copyWith(
          id: uid,
          userId: uid,
          role: resolvedRole,
          online: true,
        );
      } else {
        final existingModel = UserModel.fromFirestore(snapshot);
        final updates = <String, dynamic>{
          'online': true,
          'lastLogin': FieldValue.serverTimestamp(),
          'updatedAt': FieldValue.serverTimestamp(),
        };
        if (existingModel.name.trim().isEmpty) {
          updates['name'] = _truncate(displayName, 100);
        }
        await userRef.update(updates);
        return existingModel.copyWith(
          id: uid,
          userId: uid,
          role: resolvedRole,
          online: true,
        );
      }
    } catch (e) {
      handleFirestoreError(e, OperationType.get, userDocPath);
      rethrow;
    }
  }

  Future<void> signOut() async {
    final uid = _auth.currentUser?.uid;
    if (uid != null && uid.trim().isNotEmpty) {
      try {
        await _db.collection('users').doc(uid).update({
          'online': false,
          'updatedAt': FieldValue.serverTimestamp(),
        });
      } catch (e) {
        developer.log(
          'Failed to update offline status on sign-out: $e',
          name: 'Auth',
        );
      }
    }

    if (!kIsWeb) {
      try {
        await _ensureGoogleInitialized();
        await GoogleSignIn.instance.signOut();
      } catch (e) {
        developer.log(
          'Failed to clear Google credential state: $e',
          name: 'Auth',
        );
      }
    }

    await _auth.signOut();
  }
}

String _truncate(String value, int maxLen) {
  return value.length <= maxLen ? value : value.substring(0, maxLen);
}
