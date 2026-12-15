public class Issue {
    private static int nextIssueId = 1;

    private final int issueId;
    private String assetName;
    private String title;
    private String description;
    private String priority; // Low, Medium, High
    private String status;   // Reported, In Progress, Resolved

    public Issue(String assetName, String title, String description, String priority) {
        this(assetName, title, description, priority, "Reported");
    }

    public Issue(String assetName, String title, String description, String priority, String status) {
        this.issueId = nextIssueId++;
        setAssetName(assetName);
        setTitle(title);
        setDescription(description);
        setPriority(priority);
        setStatus(status);
    }

    public int getIssueId() {
        return issueId;
    }

    public String getAssetName() {
        return assetName;
    }

    public final void setAssetName(String assetName) {
        if (assetName == null || assetName.trim().isEmpty()) {
            throw new InvalidInputException("Asset name cannot be empty");
        }
        this.assetName = assetName.trim();
    }

    public String getTitle() {
        return title;
    }

    public final void setTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidInputException("Issue title cannot be empty");
        }
        this.title = title.trim();
    }

    public String getDescription() {
        return description;
    }

    public final void setDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            throw new InvalidInputException("Issue description cannot be empty");
        }
        this.description = description.trim();
    }

    public String getPriority() {
        return priority;
    }

    public final void setPriority(String priority) {
        if (priority == null || priority.trim().isEmpty()) {
            throw new InvalidInputException("Priority cannot be empty");
        }
        this.priority = priority.trim();
    }

    public String getStatus() {
        return status;
    }

    public final void setStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new InvalidInputException("Status cannot be empty");
        }
        this.status = status.trim();
    }

    @Override
    public String toString() {
        return "Issue{" +
                "issueId=" + issueId +
                ", assetName='" + assetName + '\'' +
                ", title='" + title + '\'' +
                ", priority='" + priority + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
