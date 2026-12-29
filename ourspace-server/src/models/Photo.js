'use strict';

const mongoose = require('mongoose');

const photoSchema = new mongoose.Schema(
  {
    coupleId: { type: mongoose.Schema.Types.ObjectId, ref: 'Couple', required: true, index: true },
    uploaderUid: { type: String, required: true, index: true },
    uploaderName: { type: String, required: true, trim: true },
    caption: { type: String, default: '', trim: true, maxlength: 500 },
    memoryDate: { type: Date, default: Date.now, index: true },
    storageFilename: { type: String, required: true },
    mimeType: { type: String, required: true },
    sizeBytes: { type: Number, required: true },
    isFavourite: { type: Boolean, default: false, index: true },
  },
  { timestamps: true }
);

photoSchema.index({ coupleId: 1, createdAt: -1 });
photoSchema.index({ coupleId: 1, memoryDate: -1 });

module.exports = mongoose.model('Photo', photoSchema);
