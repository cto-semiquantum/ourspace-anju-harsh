'use strict';

const express = require('express');
const User = require('../models/User');
const Couple = require('../models/Couple');

function createUsersRouter() {
  const router = express.Router();

  router.post('/me', async (req, res) => {
    try {
      const { uid, email, name } = req.auth;
      const requestedName = typeof req.body?.displayName === 'string' ? req.body.displayName.trim() : '';
      const displayName = requestedName || name || email.split('@')[0] || 'Partner';

      const user = await User.findOneAndUpdate(
        { firebaseUid: uid },
        {
          $set: { email, displayName },
          $setOnInsert: { firebaseUid: uid },
        },
        { new: true, upsert: true, runValidators: true }
      );

      return res.json({ user });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to save user profile.' });
    }
  });

  router.get('/me', async (req, res) => {
    try {
      const user = await User.findOne({ firebaseUid: req.auth.uid });
      if (!user) {
        return res.status(404).json({ error: 'User profile not found.' });
      }

      let couple = null;
      let partner = null;
      if (user.coupleId) {
        couple = await Couple.findById(user.coupleId);
        if (couple) {
          const partnerUid = couple.memberUids.find((id) => id !== req.auth.uid);
          if (partnerUid) {
            partner = await User.findOne({ firebaseUid: partnerUid }).select('firebaseUid displayName email');
          }
        }
      }

      return res.json({ user, couple, partner });
    } catch (err) {
      return res.status(500).json({ error: 'Failed to load user profile.' });
    }
  });

  return router;
}

module.exports = createUsersRouter;
