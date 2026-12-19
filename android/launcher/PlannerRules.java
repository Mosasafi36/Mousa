package ae.alsafi.home;
import java.time.*;import java.time.format.*;
class PlannerRules {
static String date(String s){if(s==null||s.trim().isEmpty())return "";String v=s.trim();if(!v.matches("\\d{4}-\\d{2}-\\d{2}"))throw new IllegalArgumentException("date");LocalDate d=LocalDate.parse(v,DateTimeFormatter.ISO_LOCAL_DATE);if(d.getYear()<2000||d.getYear()>2100)throw new IllegalArgumentException("year");return d.toString();}
static String title(String s){if(s==null||s.trim().isEmpty()||s.length()>800)throw new IllegalArgumentException("title");return s.trim();}
static int year(int y){if(y<2000||y>2100)throw new IllegalArgumentException("year");return y;}
static boolean matchYear(String date,int y){try{return !date(date).isEmpty()&&LocalDate.parse(date).getYear()==year(y);}catch(Exception e){return false;}}
}
