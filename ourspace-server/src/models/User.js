'use strict';

const mongoose = require('mongoose');

const userSchema = new mongoose.Schema(
  {
    firebaseUid: { type: String, required: true, unique: true, index: true },
    email: { type: String, required: true, lowercase: true, trim: true },
    displayName: { type: String, required: true, trim: true, maxlength: 60 },
    coupleId: { type: mongoose.Schema.Types.ObjectId, ref: 'Couple', default: null, index: true },
  },
  { timestamps: true }
);

module.exports = mongoose.model('User', userSchema);
