'use strict';

const http = require('http');
const path = require('path');
const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const mongoose = require('mongoose');
const { Server } = require('socket.io');
require('dotenv').config();

const { initFirebaseAdmin, createAuthMiddleware } = require('./middleware/auth');
const { createUploadMiddleware } = require('./middleware/upload');
const createUsersRouter = require('./routes/users');
const createPairingRouter = require('./routes/pairing');
const createPhotosRouter = require('./routes/photos');
const User = require('./models/User');

function createApp(options = {}) {
  const app = express();
  const server = http.createServer(app);

  const corsOrigin = process.env.CORS_ORIGIN || '*';
  const io = new Server(server, {
    cors: { origin: corsOrigin === '*' ? '*' : corsOrigin.split(',').map((s) => s.trim()) },
  });

  app.use(helmet());
  app.use(cors({ origin: corsOrigin === '*' ? '*' : corsOrigin.split(',').map((s) => s.trim()) }));
  app.use(express.json({ limit: '1mb' }));

  const limiter = rateLimit({
    windowMs: 15 * 60 * 1000,
    max: 300,
    standardHeaders: true,
    legacyHeaders: false,
  });
  app.use('/api', limiter);

  app.get('/health', (_req, res) => {
    res.json({ status: 'ok', service: 'ourspace-server' });
  });

  const requireAuth = createAuthMiddleware(options.verifyToken);
  const uploadDir = options.uploadDir || path.resolve(process.cwd(), process.env.UPLOAD_DIR || 'uploads');
  const uploadMiddleware = createUploadMiddleware(uploadDir);

  // Socket.IO authentication & couple room binding
  io.use(async (socket, next) => {
    try {
      const token = socket.handshake.auth?.token;
      if (!token) return next(new Error('Unauthorized'));

      const decoded = options.verifyToken
        ? await options.verifyToken(token)
        : await require('firebase-admin').auth().verifyIdToken(token);

      if (!decoded?.uid) return next(new Error('Unauthorized'));

      const user = await User.findOne({ firebaseUid: decoded.uid });
      socket.data.uid = decoded.uid;
      if (user?.coupleId) {
        socket.join(`couple:${user.coupleId.toString()}`);
      }
      return next();
    } catch (err) {
      return next(new Error('Unauthorized'));
    }
  });

  app.use('/api/users', requireAuth, createUsersRouter());
  app.use('/api/pairing', requireAuth, createPairingRouter(io));
  app.use('/api/photos', requireAuth, createPhotosRouter({ uploadMiddleware, uploadDir, io }));

  return { app, server, io };
}

async function start() {
  initFirebaseAdmin();
  const mongoUri = process.env.MONGODB_URI || 'mongodb://127.0.0.1:27017/ourspace';
  await mongoose.connect(mongoUri);
  console.log('[db] Connected to MongoDB');

  const port = Number(process.env.PORT || 3000);
  const { server } = createApp();
  server.listen(port, () => {
    console.log(`[server] OurSpace server listening on port ${port}`);
  });
}

if (require.main === module) {
  start().catch((err) => {
    console.error('[fatal]', err);
    process.exit(1);
  });
}

module.exports = { createApp, start };
