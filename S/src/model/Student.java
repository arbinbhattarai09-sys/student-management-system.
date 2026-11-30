package model;

public class Student {
    private int id;
    private String studentNo;
    private String name;
    private String email;
    private String major;

    public Student() {}

    public Student(String studentNo, String name, String email, String major) {
        this.studentNo = studentNo;
        this.name = name;
        this.email = email;
        this.major = major;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }

    @Override
    public String toString() {
        return id + " | " + studentNo + " | " + name + " | " + email + " | " + major;
    }
}
