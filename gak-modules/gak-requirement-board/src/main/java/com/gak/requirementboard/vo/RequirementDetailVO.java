package com.gak.requirementboard.vo;

import com.gak.attachment.vo.AttachmentVO;
import java.util.List;

/**
 * 含完整进度记录的需求详情。
 */
public class RequirementDetailVO extends RequirementListVO {

    private List<RequirementProgressLogVO> progressLogs;
    private List<AttachmentVO> attachments = List.of();

    public List<AttachmentVO> getAttachments() {
        return attachments;
    }

    public void setAttachments(List<AttachmentVO> attachments) {
        this.attachments = attachments;
    }

    public List<RequirementProgressLogVO> getProgressLogs() {
        return progressLogs;
    }

    public void setProgressLogs(List<RequirementProgressLogVO> progressLogs) {
        this.progressLogs = progressLogs;
    }
}
