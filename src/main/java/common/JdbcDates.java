package common;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;

public final class JdbcDates{
    private JdbcDates(){

    }
    public static LocalDate toLocalDate(Date sqlDate){
        return sqlDate==null?null:sqlDate.toLocalDate();
    }
    public static void setDateOrNull(PreparedStatement statement, int index, LocalDate value) throws SQLException{
        if (value==null){
            statement.setNull(index, Types.DATE);
        } else {
            statement.setDate(index, Date.valueOf(value));
        }
    }
}
