'use strict';

const fs = require('fs');
const path = require('path');
const express = require('express');
const mongoose = require('mongoose');
const User = require('../models/User');
const Couple = require('../models/Couple');
const Photo = require('../models/Photo');

async function requirePairedCouple(req, res, next) {
  try {
    const user = await User.findOne({ firebaseUid: req.auth.uid });
    if (!user || !user.coupleId) {
      return res.status(403).json({ error: 'You must be paired with a partner to access the shared gallery.' });
    }

    const couple = await Couple.findById(user.coupleId);
    if (!couple || !couple.memberUids.includes(req.auth.uid)) {
      return res.status(403).json({ error: 'Access denied: not a member of this couple.' });
    }

    if (couple.memberUids.length < 2) {
      return res.status(403).json({ error: 'Waiting for your partner to join before sharing photos.' });
    }

    req.currentUser = user;
    req.couple = couple;
    return next();
  } catch (err) {
    return res.status(500).json({ error: 'Authorization check failed.' });
  }
}

function serializePhoto(photo) {
  return {
    id: photo._id.toString(),
    coupleId: photo.coupleId.toString(),
    uploaderUid: photo.uploaderUid,
    uploaderName: photo.uploaderName,
    caption: photo.caption,
    memoryDate: photo.memoryDate,
    mimeType: photo.mimeType,
    sizeBytes: photo.sizeBytes,
    isFavourite: photo.isFavourite,
    imageUrl: `/api/photos/${photo._id.toString()}/image`,
    createdAt: photo.createdAt,
  };
}

function createPhotosRouter({ uploadMiddleware, uploadDir, io }) {
  const router = express.Router();

  router.use(requirePairedCouple);

  router.get('/', async (req, res) => {
    try {
      const filter = { coupleId: req.couple._id };
      if (req.query.favouritesOnly === 'true') {
        filter.isFavourite = true;
      }

      const sortField = req.query.sort === 'timeline' ? { memoryDate: -1, createdAt: -1 } : { createdAt: -1 };
      const photos = await Photo.find(filter).sort(sortField).limit(200);

      return res.json({ photos: photos.map(serializePhoto) });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to load photos.' });
    }
  });

  router.post('/', (req, res) => {
    uploadMiddleware.single('image')(req, res, async (uploadErr) => {
      if (uploadErr) {
        return res.status(400).json({ error: uploadErr.message || 'Invalid image upload.' });
      }
      if (!req.file) {
        return res.status(400).json({ error: 'Image file is required.' });
      }

      try {
        const caption = typeof req.body?.caption === 'string' ? req.body.caption.trim() : '';
        const parsedDate = req.body?.memoryDate ? new Date(req.body.memoryDate) : new Date();
        const memoryDate = Number.isNaN(parsedDate.getTime()) ? new Date() : parsedDate;

        const photo = await Photo.create({
          coupleId: req.couple._id,
          uploaderUid: req.auth.uid,
          uploaderName: req.currentUser.displayName,
          caption,
          memoryDate,
          storageFilename: req.file.filename,
          mimeType: req.file.mimetype,
          sizeBytes: req.file.size,
        });

        const serialized = serializePhoto(photo);
        if (io) {
          io.to(`couple:${req.couple._id.toString()}`).emit('photo:created', serialized);
        }

        return res.status(201).json({ photo: serialized });
      } catch (err) {
        fs.unlink(req.file.path, () => {});
        return res.status(500).json({ error: 'Failed to save photo.' });
      }
    });
  });

  router.get('/:id/image', async (req, res) => {
    try {
      if (!mongoose.Types.ObjectId.isValid(req.params.id)) {
        return res.status(400).json({ error: 'Invalid photo ID.' });
      }

      const photo = await Photo.findById(req.params.id);
      if (!photo || !photo.coupleId.equals(req.couple._id)) {
        return res.status(404).json({ error: 'Photo not found.' });
      }

      const filePath = path.resolve(uploadDir, path.basename(photo.storageFilename));
      if (!fs.existsSync(filePath)) {
        return res.status(404).json({ error: 'Image file missing on server.' });
      }

      res.setHeader('Content-Type', photo.mimeType);
      res.setHeader('Cache-Control', 'private, max-age=3600');
      return res.sendFile(filePath);
    } catch (err) {
      return res.status(500).json({ error: 'Failed to stream image.' });
    }
  });

  router.patch('/:id/favourite', async (req, res) => {
    try {
      if (!mongoose.Types.ObjectId.isValid(req.params.id)) {
        return res.status(400).json({ error: 'Invalid photo ID.' });
      }

      const photo = await Photo.findById(req.params.id);
      if (!photo || !photo.coupleId.equals(req.couple._id)) {
        return res.status(404).json({ error: 'Photo not found.' });
      }

      photo.isFavourite = typeof req.body?.isFavourite === 'boolean' ? req.body.isFavourite : !photo.isFavourite;
      await photo.save();

      const serialized = serializePhoto(photo);
      if (io) {
        io.to(`couple:${req.couple._id.toString()}`).emit('photo:updated', serialized);
      }

      return res.json({ photo: serialized });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to update favourite.' });
    }
  });

  router.delete('/:id', async (req, res) => {
    try {
      if (!mongoose.Types.ObjectId.isValid(req.params.id)) {
        return res.status(400).json({ error: 'Invalid photo ID.' });
      }

      const photo = await Photo.findById(req.params.id);
      if (!photo || !photo.coupleId.equals(req.couple._id)) {
        return res.status(404).json({ error: 'Photo not found.' });
      }

      if (photo.uploaderUid !== req.auth.uid) {
        return res.status(403).json({ error: 'Only the uploader can delete this photo.' });
      }

      const filePath = path.resolve(uploadDir, path.basename(photo.storageFilename));
      await photo.deleteOne();
      fs.unlink(filePath, () => {});

      if (io) {
        io.to(`couple:${req.couple._id.toString()}`).emit('photo:deleted', { id: req.params.id });
      }

      return res.json({ deleted: true, id: req.params.id });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to delete photo.' });
    }
  });

  return router;
}

module.exports = createPhotosRouter;
