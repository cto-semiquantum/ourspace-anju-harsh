'use strict';

const admin = require('firebase-admin');

function initFirebaseAdmin() {
  if (admin.apps.length) return;

  const projectId = process.env.FIREBASE_PROJECT_ID;
  const clientEmail = process.env.FIREBASE_CLIENT_EMAIL;
  const privateKey = process.env.FIREBASE_PRIVATE_KEY
    ? process.env.FIREBASE_PRIVATE_KEY.replace(/\\n/g, '\n')
    : undefined;

  if (projectId && clientEmail && privateKey) {
    admin.initializeApp({
      credential: admin.credential.cert({ projectId, clientEmail, privateKey }),
    });
  } else {
    console.warn('[auth] Firebase Admin credentials not configured in environment.');
  }
}

function createAuthMiddleware(customVerifier) {
  return async function requireAuth(req, res, next) {
    const authHeader = req.headers.authorization || '';
    if (!authHeader.startsWith('Bearer ')) {
      return res.status(401).json({ error: 'Missing or invalid Authorization header.' });
    }

    const idToken = authHeader.slice(7).trim();
    if (!idToken) {
      return res.status(401).json({ error: 'Empty bearer token.' });
    }

    try {
      const decoded = customVerifier
        ? await customVerifier(idToken)
        : await admin.auth().verifyIdToken(idToken);

      if (!decoded || !decoded.uid) {
        return res.status(401).json({ error: 'Invalid token payload.' });
      }

      req.auth = {
        uid: decoded.uid,
        email: decoded.email || '',
        name: decoded.name || '',
      };
      return next();
    } catch (err) {
      return res.status(401).json({ error: 'Unauthorized: invalid or expired token.' });
    }
  };
}

module.exports = { initFirebaseAdmin, createAuthMiddleware };
