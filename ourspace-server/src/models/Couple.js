'use strict';

const mongoose = require('mongoose');

const coupleSchema = new mongoose.Schema(
  {
    inviteCode: { type: String, required: true, unique: true, uppercase: true, minlength: 8, maxlength: 8, index: true },
    memberUids: {
      type: [String],
      validate: {
        validator: (arr) => arr.length >= 1 && arr.length <= 2,
        message: 'A couple can have at most 2 members.',
      },
      required: true,
    },
    createdByUid: { type: String, required: true },
    pairedAt: { type: Date, default: null },
  },
  { timestamps: true }
);

module.exports = mongoose.model('Couple', coupleSchema);
