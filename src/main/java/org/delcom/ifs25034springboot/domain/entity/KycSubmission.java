package org.delcom.ifs25034springboot.domain.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Pengajuan calon nasabah beserta hasil analisis risiko dan keputusan petugas. */
public class KycSubmission implements Identifiable<Integer> {

    private Integer id;
    private Integer userId;
    private String applicantName;
    private String nikMasked;
    private String phoneHash;
    private String deviceId = "";
    private boolean addressVerifiable = true;
    private Segment segment;
    private String occupation;
    private String sector;
    private long declaredIncome;
    private long expectedMutation;
    private String accountPurpose;
    private MutationPattern mutationPattern = MutationPattern.CONSISTENT;
    private long dailyRevenue;
    private int workDaysPerMonth;
    private long monthlyCost;
    private boolean altEvidenceComplete;
    private boolean docSuspicious;
    private boolean pepRelated;
    private String docPath;
    private int riskScore;
    private RiskLevel riskLevel = RiskLevel.LOW;
    private List<RiskFactor> riskFactors = new ArrayList<>();
    private ComplianceTier complianceTier = ComplianceTier.SDD;
    private List<String> extraDocuments = new ArrayList<>();
    private Integer clusterId;
    private int clusterSize = 1;
    private long recommendedLimit;
    private long netCashflow;
    private String narrative = "";
    private List<String> callQuestions = new ArrayList<>();
    private KycStatus status = KycStatus.PENDING;
    private String decisionReason;
    private String decisionMemo;
    private LocalDateTime decidedAt;
    private LocalDateTime createdAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getNikMasked() {
        return nikMasked;
    }

    public void setNikMasked(String nikMasked) {
        this.nikMasked = nikMasked;
    }

    public String getPhoneHash() {
        return phoneHash;
    }

    public void setPhoneHash(String phoneHash) {
        this.phoneHash = phoneHash;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public boolean isAddressVerifiable() {
        return addressVerifiable;
    }

    public void setAddressVerifiable(boolean addressVerifiable) {
        this.addressVerifiable = addressVerifiable;
    }

    public Segment getSegment() {
        return segment;
    }

    public void setSegment(Segment segment) {
        this.segment = segment;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public long getDeclaredIncome() {
        return declaredIncome;
    }

    public void setDeclaredIncome(long declaredIncome) {
        this.declaredIncome = declaredIncome;
    }

    public long getExpectedMutation() {
        return expectedMutation;
    }

    public void setExpectedMutation(long expectedMutation) {
        this.expectedMutation = expectedMutation;
    }

    public String getAccountPurpose() {
        return accountPurpose;
    }

    public void setAccountPurpose(String accountPurpose) {
        this.accountPurpose = accountPurpose;
    }

    public MutationPattern getMutationPattern() {
        return mutationPattern;
    }

    public void setMutationPattern(MutationPattern mutationPattern) {
        this.mutationPattern = mutationPattern;
    }

    public long getDailyRevenue() {
        return dailyRevenue;
    }

    public void setDailyRevenue(long dailyRevenue) {
        this.dailyRevenue = dailyRevenue;
    }

    public int getWorkDaysPerMonth() {
        return workDaysPerMonth;
    }

    public void setWorkDaysPerMonth(int workDaysPerMonth) {
        this.workDaysPerMonth = workDaysPerMonth;
    }

    public long getMonthlyCost() {
        return monthlyCost;
    }

    public void setMonthlyCost(long monthlyCost) {
        this.monthlyCost = monthlyCost;
    }

    public boolean isAltEvidenceComplete() {
        return altEvidenceComplete;
    }

    public void setAltEvidenceComplete(boolean altEvidenceComplete) {
        this.altEvidenceComplete = altEvidenceComplete;
    }

    public boolean isDocSuspicious() {
        return docSuspicious;
    }

    public void setDocSuspicious(boolean docSuspicious) {
        this.docSuspicious = docSuspicious;
    }

    public boolean isPepRelated() {
        return pepRelated;
    }

    public void setPepRelated(boolean pepRelated) {
        this.pepRelated = pepRelated;
    }

    public String getDocPath() {
        return docPath;
    }

    public void setDocPath(String docPath) {
        this.docPath = docPath;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public List<RiskFactor> getRiskFactors() {
        return riskFactors;
    }

    public void setRiskFactors(List<RiskFactor> riskFactors) {
        this.riskFactors = riskFactors;
    }

    public ComplianceTier getComplianceTier() {
        return complianceTier;
    }

    public void setComplianceTier(ComplianceTier complianceTier) {
        this.complianceTier = complianceTier;
    }

    public List<String> getExtraDocuments() {
        return extraDocuments;
    }

    public void setExtraDocuments(List<String> extraDocuments) {
        this.extraDocuments = extraDocuments;
    }

    public Integer getClusterId() {
        return clusterId;
    }

    public void setClusterId(Integer clusterId) {
        this.clusterId = clusterId;
    }

    public int getClusterSize() {
        return clusterSize;
    }

    public void setClusterSize(int clusterSize) {
        this.clusterSize = clusterSize;
    }

    public long getRecommendedLimit() {
        return recommendedLimit;
    }

    public void setRecommendedLimit(long recommendedLimit) {
        this.recommendedLimit = recommendedLimit;
    }

    public long getNetCashflow() {
        return netCashflow;
    }

    public void setNetCashflow(long netCashflow) {
        this.netCashflow = netCashflow;
    }

    public String getNarrative() {
        return narrative;
    }

    public void setNarrative(String narrative) {
        this.narrative = narrative;
    }

    public List<String> getCallQuestions() {
        return callQuestions;
    }

    public void setCallQuestions(List<String> callQuestions) {
        this.callQuestions = callQuestions;
    }

    public KycStatus getStatus() {
        return status;
    }

    public void setStatus(KycStatus status) {
        this.status = status;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void setDecisionReason(String decisionReason) {
        this.decisionReason = decisionReason;
    }

    public String getDecisionMemo() {
        return decisionMemo;
    }

    public void setDecisionMemo(String decisionMemo) {
        this.decisionMemo = decisionMemo;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
