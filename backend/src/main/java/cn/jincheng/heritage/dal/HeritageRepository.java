package cn.jincheng.heritage.dal;

import cn.jincheng.common.BizException;
import cn.jincheng.common.PageResult;
import java.sql.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** 业务查询的分页、绑定参数及数据库列名转换。动态表名与字段只能来自服务端常量。 */
@Repository
public class HeritageRepository {
    private final JdbcTemplate db;

    public HeritageRepository(JdbcTemplate db) {
        this.db = db;
    }

    private static String property(String column) {
        StringBuilder name = new StringBuilder();
        boolean uppercase = false;
        for (char ch : column.toLowerCase(Locale.ROOT).toCharArray()) {
            if (ch == '_') {
                uppercase = true;
            } else {
                name.append(uppercase ? Character.toUpperCase(ch) : ch);
                uppercase = false;
            }
        }
        return name.toString();
    }

    private static final RowMapper<Map<String, Object>> ROW = (rs, index) -> {
        Map<String, Object> row = new LinkedHashMap<>();
        ResultSetMetaData meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            Object value = rs.getObject(i);
            row.put(property(meta.getColumnLabel(i)), value instanceof Timestamp ts ? ts.toLocalDateTime() : value);
        }
        return row;
    };

    public List<Map<String, Object>> list(String sql, Object... args) {
        return db.query(sql, ROW, args);
    }

    public Map<String, Object> one(String sql, Object... args) {
        return list(sql, args).stream().findFirst().orElseThrow(() -> new BizException(404, "记录不存在"));
    }

    public long count(String sql, Object... args) {
        return Objects.requireNonNull(db.queryForObject(sql, Long.class, args));
    }

    public int update(String sql, Object... args) {
        return db.update(sql, args);
    }

    public long insert(String sql, Object... args) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        db.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    public PageResult<Map<String, Object>> page(String fields, String from, String order,
                                                List<Object> args, int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(400, "页码须为正数，每页须为 1 至 100 条");
        }
        long total = count("SELECT COUNT(*) " + from, args.toArray());
        List<Object> bound = new ArrayList<>(args);
        bound.add(size);
        bound.add((long)(page - 1) * size);
        return new PageResult<>(list("SELECT " + fields + " " + from + " ORDER BY " + order
                + " LIMIT ? OFFSET ?", bound.toArray()), total);
    }
}
