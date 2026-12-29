'use strict';

const crypto = require('crypto');
const express = require('express');
const User = require('../models/User');
const Couple = require('../models/Couple');

const CODE_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function generateInviteCode(length = 8) {
  const bytes = crypto.randomBytes(length);
  let code = '';
  for (let i = 0; i < length; i++) {
    code += CODE_ALPHABET[bytes[i] % CODE_ALPHABET.length];
  }
  return code;
}

function createPairingRouter(io) {
  const router = express.Router();

  router.post('/create', async (req, res) => {
    try {
      const uid = req.auth.uid;
      const user = await User.findOne({ firebaseUid: uid });
      if (!user) {
        return res.status(404).json({ error: 'Complete your profile before pairing.' });
      }

      if (user.coupleId) {
        const existing = await Couple.findById(user.coupleId);
        if (existing) {
          return res.status(409).json({ error: 'You are already in a couple or have an active invite.', couple: existing });
        }
      }

      let couple = null;
      for (let attempt = 0; attempt < 5; attempt++) {
        const inviteCode = generateInviteCode(8);
        try {
          couple = await Couple.create({
            inviteCode,
            memberUids: [uid],
            createdByUid: uid,
          });
          break;
        } catch (err) {
          if (err.code !== 11000) throw err;
        }
      }

      if (!couple) {
        return res.status(500).json({ error: 'Could not generate a unique invite code.' });
      }

      user.coupleId = couple._id;
      await user.save();

      return res.status(201).json({ couple });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to create invite code.' });
    }
  });

  router.post('/redeem', async (req, res) => {
    try {
      const uid = req.auth.uid;
      const rawCode = typeof req.body?.inviteCode === 'string' ? req.body.inviteCode.trim().toUpperCase() : '';
      if (!/^[A-Z0-9]{8}$/.test(rawCode)) {
        return res.status(400).json({ error: 'Invite code must be 8 alphanumeric characters.' });
      }

      const user = await User.findOne({ firebaseUid: uid });
      if (!user) {
        return res.status(404).json({ error: 'Complete your profile before pairing.' });
      }
      if (user.coupleId) {
        return res.status(409).json({ error: 'You are already paired.' });
      }

      const couple = await Couple.findOneAndUpdate(
        {
          inviteCode: rawCode,
          createdByUid: { $ne: uid },
          $expr: { $eq: [{ $size: '$memberUids' }, 1] },
        },
        {
          $push: { memberUids: uid },
          $set: { pairedAt: new Date() },
        },
        { new: true }
      );

      if (!couple) {
        return res.status(404).json({ error: 'Invalid, expired, or already-used invite code.' });
      }

      user.coupleId = couple._id;
      await user.save();

      if (io) {
        io.to(`couple:${couple._id.toString()}`).emit('couple:paired', {
          coupleId: couple._id.toString(),
          pairedAt: couple.pairedAt,
        });
      }

      return res.json({ couple });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to redeem invite code.' });
    }
  });

  router.get('/status', async (req, res) => {
    try {
      const user = await User.findOne({ firebaseUid: req.auth.uid });
      if (!user || !user.coupleId) {
        return res.json({ paired: false, couple: null, partner: null });
      }

      const couple = await Couple.findById(user.coupleId);
      if (!couple) {
        return res.json({ paired: false, couple: null, partner: null });
      }

      const partnerUid = couple.memberUids.find((id) => id !== req.auth.uid);
      const partner = partnerUid
        ? await User.findOne({ firebaseUid: partnerUid }).select('firebaseUid displayName email')
        : null;

      return res.json({
        paired: couple.memberUids.length === 2,
        couple,
        partner,
      });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to fetch pairing status.' });
    }
  });

  return router;
}

module.exports = createPairingRouter;
