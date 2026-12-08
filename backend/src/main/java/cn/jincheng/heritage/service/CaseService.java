package cn.jincheng.heritage.service;

import cn.jincheng.common.*;
import cn.jincheng.heritage.controller.vo.BusinessRequests.*;
import cn.jincheng.heritage.dal.HeritageRepository;
import cn.jincheng.security.CurrentUser;
import cn.jincheng.system.AuditService;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static cn.jincheng.heritage.controller.vo.BusinessRequests.text;

/** 权属、隐患、资源与下载申请共用流程记录；每个类别有独立的写入校验和状态转换。 */
@Service
public class CaseService {
    private static final String FIELDS = "c.*,a.name archive_name,u.display_name creator_name";
    private static final String FROM = " FROM heritage_case c LEFT JOIN heritage_archive a ON a.id=c.archive_id"
            + " JOIN sys_user u ON u.id=c.creator_id ";
    private final HeritageRepository db;
    private final AuditService audit;

    public CaseService(HeritageRepository db, AuditService audit) {
        this.db = db;
        this.audit = audit;
    }

    static boolean digital(CaseKind kind) {
        return kind == CaseKind.RESOURCE || kind == CaseKind.DOWNLOAD;
    }

    static String permission(CaseKind kind, String action) {
        return (digital(kind) ? "resource:" : "workflow:") + action;
    }

    static void require(String permission) {
        if (!CurrentUser.has(permission)) throw new BizException(403, "当前账号缺少该操作权限");
    }

    static long number(Map<String,Object> row,String key) {
        return ((Number)row.get(key)).longValue();
    }

    static boolean mine(Map<String,Object> row) {
        return number(row,"creatorId") == CurrentUser.id();
    }

    private static boolean shared(String status) {
        return Set.of("已上架","已生效","已闭环").contains(status);
    }

    public PageResult<Map<String,Object>> list(CaseKind kind, int page, int size, String keyword, String status,
                                               boolean mineOnly, Long directoryId) {
        require(permission(kind,"read"));
        String from = FROM + "WHERE c.kind=? AND (c.title LIKE ? OR a.name LIKE ?)";
        String pattern = "%" + text(keyword) + "%";
        List<Object> args = new ArrayList<>(List.of(kind.name(),pattern,pattern));
        if (mineOnly) {
            from += " AND c.creator_id=?";
            args.add(CurrentUser.id());
        } else if (!CurrentUser.has(permission(kind,"review"))) {
            from += " AND (c.creator_id=? OR c.status IN ('已上架','已生效','已闭环'))";
            args.add(CurrentUser.id());
        }
        if (!text(status).isEmpty()) {
            List<String> statuses = Arrays.stream(status.split(",")).map(String::trim).distinct().toList();
            if (statuses.isEmpty() || statuses.size() > 16) throw new BizException(400,"状态筛选无效");
            from += " AND c.status IN (" + String.join(",", Collections.nCopies(statuses.size(),"?")) + ")";
            args.addAll(statuses);
        }
        if (directoryId != null) {
            from += " AND c.directory_id=?";
            args.add(directoryId);
        }
        return db.page(FIELDS,from,"c.updated_at DESC,c.id DESC",args,page,size);
    }

    private Map<String,Object> get(long id) {
        return db.one("SELECT " + FIELDS + FROM + "WHERE c.id=?",id);
    }

    public Map<String,Object> detail(long id) {
        Map<String,Object> row = get(id);
        CaseKind kind = CaseKind.valueOf((String)row.get("kind"));
        require(permission(kind,"read"));
        if (!mine(row) && !shared((String)row.get("status")) && !CurrentUser.has(permission(kind,"review")))
            throw new BizException(403, "此业务单仅申请人或审核人可见");
        row.put("history",db.list("SELECT h.action,h.note,h.created_at,u.display_name actor_name FROM heritage_history h"
                + " JOIN sys_user u ON u.id=h.actor_id WHERE case_id=? ORDER BY h.id",id));
        return row;
    }

    private void attach(Long fileId) {
        if (fileId == null) return;
        Map<String,Object> file = db.one("SELECT creator_id FROM heritage_file WHERE id=? FOR UPDATE", fileId);
        if (!mine(file)) throw new BizException(403, "只能挂接本人上传的附件");
        if (db.count("SELECT COUNT(*) FROM heritage_case WHERE file_id=?", fileId) > 0)
            throw new BizException(409, "此文件已挂接，请重新选择文件");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new BizException(400,message);
    }

    @Transactional
    public Map<String,Object> create(CaseCreate req) {
        CaseKind kind = req.kind();
        require(permission(kind,kind == CaseKind.DOWNLOAD ? "apply" : "write"));
        String oldOwner = "";
        Long archive = null, resource = null, directory = null, file = null;
        switch (kind) {
            case PROPERTY, HAZARD -> {
                check(req.archiveId() != null, "请选择关联档案");
                archive = req.archiveId();
                Map<String,Object> row = db.one("SELECT owner_unit,creator_id FROM heritage_archive WHERE id=?",archive);
                if (kind == CaseKind.PROPERTY) {
                    check(req.fileId() != null && !text(req.newOwner()).isEmpty(), "请上传变更依据并填写新权属单位");
                    oldOwner = (String)row.get("ownerUnit");
                    check(!oldOwner.equals(text(req.newOwner())), "新旧权属单位须不同");
                } else {
                    check(Set.of("一级","二级","三级").contains(text(req.severity())) && !text(req.category()).isEmpty(),
                        "请填写隐患类型与等级");
                }
                file = req.fileId();
            }
            case RESOURCE -> {
                check(req.fileId() != null && req.directoryId() != null, "请选择资源文件和所属目录");
                directory = req.directoryId();
                db.one("SELECT id FROM heritage_directory WHERE id=?",directory);
                file = req.fileId();
            }
            case DOWNLOAD -> {
                check(req.resourceId() != null, "请选择下载资源");
                resource = req.resourceId();
                var selected = get(resource);
                check("RESOURCE".equals(selected.get("kind")) && "已上架".equals(selected.get("status")), "仅能申请已上架的资源");
            }
        }
        attach(file);
        String status = digital(kind) ? "待审核" : "待初审";
        long id = db.insert("INSERT INTO heritage_case(kind,title,description,category,severity,archive_id,old_owner,"
                + "new_owner,directory_id,file_id,resource_id,creator_id,status) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                kind.name(),text(req.title()),text(req.description()),text(req.category()),text(req.severity()),archive,
                oldOwner,text(req.newOwner()),directory,file,resource,CurrentUser.id(),status);
        event(id,"提交申请",text(req.description()));
        notifyReviewers(kind,id,text(req.title()));
        audit.record("提交业务单",kind.name() + " #" + id);
        return get(id);
    }

    private void event(long id,String action,String note) {
        db.update("INSERT INTO heritage_history(case_id,actor_id,action,note) VALUES(?,?,?,?)",id,CurrentUser.id(),action,note);
    }

    private void notifyReviewers(CaseKind kind,long id,String title) {
        db.update("INSERT INTO heritage_message(user_id,title) SELECT u.id,? FROM sys_user u JOIN sys_role_permission p "
                + "ON u.role_id=p.role_id WHERE u.enabled=1 AND p.permission_code=? AND u.id<>?",
                "待审核 #" + id + " · " + title,permission(kind,"review"),CurrentUser.id());
    }

    /** 锁定流程单后校验申请人、审级与权限。最终复核与产权回写同事务，旧权属变动后须另行申请。 */
    @Transactional
    public Map<String,Object> act(long id, CaseAction req) {
        Map<String,Object> row = db.one("SELECT * FROM heritage_case WHERE id=? FOR UPDATE",id);
        CaseKind kind = CaseKind.valueOf((String)row.get("kind"));
        String current = (String)row.get("status");
        boolean review = req.action() == Action.APPROVE || req.action() == Action.REJECT;
        require(permission(kind,review ? "review" : "write"));
        if (review) {
            if (mine(row)) throw new BizException(403, "不能审核本人发起的业务单");
            if (current.contains("复核") && row.get("lastReviewerId") != null
                    && number(row,"lastReviewerId") == CurrentUser.id())
                throw new BizException(403, "复核须由另一名审核人完成");
        } else if (!mine(row)) {
            throw new BizException(403, "只有上报人可以补充或填报此单");
        }
        String next = CaseTransition.next(kind,current,req.action());
        if ("已生效".equals(next)) {
            int affected = db.update("UPDATE heritage_archive SET owner_unit=?,ownership_status='权属清晰',"
                    + "updated_at=CURRENT_TIMESTAMP(6),version=version+1 WHERE id=? AND owner_unit=?",
                    row.get("newOwner"),row.get("archiveId"),row.get("oldOwner"));
            if (affected != 1) throw new BizException(409,"档案权属已更新，请驳回后按最新权属发起新单");
        }
        db.update("UPDATE heritage_case SET status=?,last_reviewer_id=?,updated_at=CURRENT_TIMESTAMP(6) WHERE id=?",
                next,review ? CurrentUser.id() : null,id);
        event(id,next,text(req.note()));
        db.update("INSERT INTO heritage_message(user_id,title) VALUES(?,?)",row.get("creatorId"),
                "#" + id + " " + row.get("title") + " · " + next);
        if (next.contains("审") || next.contains("复核")) notifyReviewers(kind,id,(String)row.get("title"));
        audit.record("业务流转 · " + next,kind.name() + " #" + id);
        return get(id);
    }

    /** 上架只公开元数据。实际内容仅签发给申请通过者，或允许核验材料的审核人和提交者。 */
    @Transactional
    public Map<String,Object> content(long id, boolean download) {
        var row = get(id);
        CaseKind kind = CaseKind.valueOf((String)row.get("kind"));
        Long fileId;
        require(permission(kind,"read"));
        if (download) {
            if (kind != CaseKind.DOWNLOAD || !mine(row) || !"已通过".equals(row.get("status")))
                throw new BizException(403,"须使用本人已通过的下载申请");
            fileId = number(get(number(row,"resourceId")),"fileId");
            event(id,"下载","通过已批准申请下载文件");
        } else {
            if (!mine(row) && !CurrentUser.has(permission(kind,"review"))) throw new BizException(403,"无权读取原始附件");
            if (row.get("fileId") == null) throw new BizException(404,"未挂接附件");
            fileId = number(row,"fileId");
        }
        audit.record(download ? "下载已授权资源" : "查看原始附件","业务单 #" + id);
        return db.one("SELECT name,content FROM heritage_file WHERE id=?",fileId);
    }
}
