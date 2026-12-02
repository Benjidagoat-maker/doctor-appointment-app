import 'dart:convert';
import 'dart:developer' as developer;

import 'package:firebase_auth/firebase_auth.dart';
import 'package:google_sign_in/google_sign_in.dart';

class AppException implements Exception {
  AppException(this.message);
  final String message;

  @override
  String toString() => message;
}

enum OperationType {
  create('create'),
  update('update'),
  delete('delete'),
  list('list'),
  get('get'),
  write('write');

  const OperationType(this.value);
  final String value;
}

String handleFirestoreError(
  Object error,
  OperationType operationType,
  String? path,
) {
  User? currentUser;
  try {
    currentUser = FirebaseAuth.instance.currentUser;
  } catch (_) {
    currentUser = null;
  }

  final providerInfoList = currentUser?.providerData
          .map((provider) => {
                'providerId': provider.providerId,
                'email': provider.email,
              })
          .toList() ??
      const <Map<String, dynamic>>[];

  final authInfo = {
    'userId': currentUser?.uid,
    'email': currentUser?.email,
    'emailVerified': currentUser?.emailVerified,
    'tenantId': currentUser?.tenantId,
    'providerInfo': providerInfoList,
  };

  final errorMessage = error is FirebaseException
      ? (error.message ?? error.toString())
      : error.toString();

  final errorInfo = {
    'error': errorMessage,
    'operationType': operationType.value,
    'path': path,
    'authInfo': authInfo,
  };

  final jsonString = jsonEncode(errorInfo);
  developer.log('Firestore Error: $jsonString', name: 'FirestoreError');
  return jsonString;
}

String describeError(Object error) {
  if (error is AppException) {
    return error.message;
  }

  if (error is GoogleSignInException) {
    return error.description?.trim().isNotEmpty == true
        ? error.description!
        : 'Sign in failed.';
  }

  if (error is FirebaseException) {
    switch (error.code) {
      case 'unavailable':
        return 'Cannot reach the database. Check your internet connection and try again.';
      case 'permission-denied':
        return 'Access denied by security rules. Please sign in again or contact support.';
      case 'failed-precondition':
        return error.message?.trim().isNotEmpty == true
            ? error.message!
            : 'Action cannot be completed right now.';
      case 'not-found':
        return 'Requested record was not found.';
      default:
        return error.message?.trim().isNotEmpty == true
            ? error.message!
            : 'Database request failed.';
    }
  }

  final msg = error.toString();
  if (msg.startsWith('Exception: ')) {
    final cleaned = msg.substring('Exception: '.length).trim();
    if (cleaned.isNotEmpty) return cleaned;
  }
  if (msg.startsWith('Bad state: ')) {
    final cleaned = msg.substring('Bad state: '.length).trim();
    if (cleaned.isNotEmpty) return cleaned;
  }
  return msg.trim().isNotEmpty
      ? msg
      : 'Something went wrong. Please try again.';
}
