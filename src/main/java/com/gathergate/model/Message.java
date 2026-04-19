package com.gathergate.model;

import java.time.LocalDateTime;

public class Message {
    private int messageId;
    private int senderId;
    private int receiverId;
    private String content;
    private String fileAttachmentPath;
    private String fileName;
    private LocalDateTime sentAt;

    public Message() {}

    public Message(int senderId, int receiverId, String content, String fileAttachmentPath, String fileName) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.content = content;
        this.fileAttachmentPath = fileAttachmentPath;
        this.fileName = fileName;
    }

    public int getMessageId() { return messageId; }
    public void setMessageId(int messageId) { this.messageId = messageId; }

    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }

    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getFileAttachmentPath() { return fileAttachmentPath; }
    public void setFileAttachmentPath(String fileAttachmentPath) { this.fileAttachmentPath = fileAttachmentPath; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
}
