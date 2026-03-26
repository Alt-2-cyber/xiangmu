package main

import (
	"encoding/json"
	"fmt"
	"time"

	"github.com/hyperledger/fabric-contract-api-go/contractapi"
)

// EvidenceContract 证据智能合约
type EvidenceContract struct {
	contractapi.Contract
}

// Evidence 证据结构
type Evidence struct {
	EventID     string `json:"eventId"`
	Hash        string `json:"hash"`
	Type        string `json:"type"`
	RefID       string `json:"refId"`
	Timestamp   string `json:"timestamp"`
	Metadata    string `json:"metadata"`
	TxID        string `json:"txId"`
	BlockNumber int    `json:"blockNumber"`
	CreatedBy   string `json:"createdBy"`
}

// PutEvidence 存储证据到链上
func (c *EvidenceContract) PutEvidence(
	ctx contractapi.TransactionContextInterface,
	eventID string,
	hash string,
	evidenceType string,
	refID string,
	timestamp string,
	metadata string,
) (*Evidence, error) {
	// 检查是否已存在
	existing, err := ctx.GetStub().GetState(eventID)
	if err != nil {
		return nil, fmt.Errorf("failed to read from state: %v", err)
	}
	if existing != nil {
		return nil, fmt.Errorf("evidence already exists: %s", eventID)
	}

	// 创建证据
	evidence := &Evidence{
		EventID:     eventID,
		Hash:        hash,
		Type:        evidenceType,
		RefID:       refID,
		Timestamp:   timestamp,
		Metadata:    metadata,
		TxID:        ctx.GetStub().GetTxID(),
		BlockNumber: 0, // 将在提交后更新
		CreatedBy:   ctx.GetStub().GetCreator(),
	}

	// 序列化
	evidenceJSON, err := json.Marshal(evidence)
	if err != nil {
		return nil, fmt.Errorf("failed to marshal evidence: %v", err)
	}

	// 存储到状态数据库
	err = ctx.GetStub().PutState(eventID, evidenceJSON)
	if err != nil {
		return nil, fmt.Errorf("failed to put state: %v", err)
	}

	// 发送事件
	eventPayload, _ := json.Marshal(evidence)
	err = ctx.GetStub().SetEvent("EvidenceCreated", eventPayload)
	if err != nil {
		return nil, fmt.Errorf("failed to set event: %v", err)
	}

	return evidence, nil
}

// GetEvidence 查询证据
func (c *EvidenceContract) GetEvidence(
	ctx contractapi.TransactionContextInterface,
	eventID string,
) (*Evidence, error) {
	evidenceJSON, err := ctx.GetStub().GetState(eventID)
	if err != nil {
		return nil, fmt.Errorf("failed to read from state: %v", err)
	}
	if evidenceJSON == nil {
		return nil, fmt.Errorf("evidence not found: %s", eventID)
	}

	var evidence Evidence
	err = json.Unmarshal(evidenceJSON, &evidence)
	if err != nil {
		return nil, fmt.Errorf("failed to unmarshal evidence: %v", err)
	}

	return &evidence, nil
}

// VerifyEvidence 验证证据是否存在
func (c *EvidenceContract) VerifyEvidence(
	ctx contractapi.TransactionContextInterface,
	hash string,
) (bool, error) {
	// 查询所有证据
	resultsIterator, err := ctx.GetStub().GetStateByRange("", "")
	if err != nil {
		return false, fmt.Errorf("failed to get state by range: %v", err)
	}
	defer resultsIterator.Close()

	for resultsIterator.HasNext() {
		queryResponse, err := resultsIterator.Next()
		if err != nil {
			return false, fmt.Errorf("failed to get next: %v", err)
		}

		var evidence Evidence
		err = json.Unmarshal(queryResponse.Value, &evidence)
		if err != nil {
			continue
		}

		if evidence.Hash == hash {
			return true, nil
		}
	}

	return false, nil
}

// QueryByType 按类型查询证据
func (c *EvidenceContract) QueryByType(
	ctx contractapi.TransactionContextInterface,
	evidenceType string,
) ([]*Evidence, error) {
	queryString := fmt.Sprintf(`{"selector":{"type":"%s"}}`, evidenceType)

	resultsIterator, err := ctx.GetStub().GetQueryResult(queryString)
	if err != nil {
		return nil, fmt.Errorf("failed to get query result: %v", err)
	}
	defer resultsIterator.Close()

	var evidences []*Evidence
	for resultsIterator.HasNext() {
		queryResponse, err := resultsIterator.Next()
		if err != nil {
			return nil, fmt.Errorf("failed to get next: %v", err)
		}

		var evidence Evidence
		err = json.Unmarshal(queryResponse.Value, &evidence)
		if err != nil {
			continue
		}

		evidences = append(evidences, &evidence)
	}

	return evidences, nil
}

// QueryByRefID 按关联 ID 查询证据
func (c *EvidenceContract) QueryByRefID(
	ctx contractapi.TransactionContextInterface,
	refID string,
) ([]*Evidence, error) {
	queryString := fmt.Sprintf(`{"selector":{"refId":"%s"}}`, refID)

	resultsIterator, err := ctx.GetStub().GetQueryResult(queryString)
	if err != nil {
		return nil, fmt.Errorf("failed to get query result: %v", err)
	}
	defer resultsIterator.Close()

	var evidences []*Evidence
	for resultsIterator.HasNext() {
		queryResponse, err := resultsIterator.Next()
		if err != nil {
			return nil, fmt.Errorf("failed to get next: %v", err)
		}

		var evidence Evidence
		err = json.Unmarshal(queryResponse.Value, &evidence)
		if err != nil {
			continue
		}

		evidences = append(evidences, &evidence)
	}

	return evidences, nil
}

// GetHistory 获取证据历史
func (c *EvidenceContract) GetHistory(
	ctx contractapi.TransactionContextInterface,
	eventID string,
) ([]*Evidence, error) {
	resultsIterator, err := ctx.GetStub().GetHistoryForKey(eventID)
	if err != nil {
		return nil, fmt.Errorf("failed to get history: %v", err)
	}
	defer resultsIterator.Close()

	var evidences []*Evidence
	for resultsIterator.HasNext() {
		queryResponse, err := resultsIterator.Next()
		if err != nil {
			return nil, fmt.Errorf("failed to get next: %v", err)
		}

		var evidence Evidence
		err = json.Unmarshal(queryResponse.Value, &evidence)
		if err != nil {
			continue
		}

		evidences = append(evidences, &evidence)
	}

	return evidences, nil
}

// UpdateEvidence 更新证据
func (c *EvidenceContract) UpdateEvidence(
	ctx contractapi.TransactionContextInterface,
	eventID string,
	metadata string,
) (*Evidence, error) {
	// 查询现有证据
	evidence, err := c.GetEvidence(ctx, eventID)
	if err != nil {
		return nil, err
	}

	// 更新元数据
	evidence.Metadata = metadata
	evidence.TxID = ctx.GetStub().GetTxID()

	// 序列化
	evidenceJSON, err := json.Marshal(evidence)
	if err != nil {
		return nil, fmt.Errorf("failed to marshal evidence: %v", err)
	}

	// 存储到状态数据库
	err = ctx.GetStub().PutState(eventID, evidenceJSON)
	if err != nil {
		return nil, fmt.Errorf("failed to put state: %v", err)
	}

	// 发送事件
	eventPayload, _ := json.Marshal(evidence)
	err = ctx.GetStub().SetEvent("EvidenceUpdated", eventPayload)
	if err != nil {
		return nil, fmt.Errorf("failed to set event: %v", err)
	}

	return evidence, nil
}

// DeleteEvidence 删除证据
func (c *EvidenceContract) DeleteEvidence(
	ctx contractapi.TransactionContextInterface,
	eventID string,
) error {
	// 检查是否存在
	evidence, err := c.GetEvidence(ctx, eventID)
	if err != nil {
		return err
	}

	// 删除
	err = ctx.GetStub().DelState(eventID)
	if err != nil {
		return fmt.Errorf("failed to delete state: %v", err)
	}

	// 发送事件
	eventPayload, _ := json.Marshal(evidence)
	err = ctx.GetStub().SetEvent("EvidenceDeleted", eventPayload)
	if err != nil {
		return fmt.Errorf("failed to set event: %v", err)
	}

	return nil
}

// GetStatistics 获取统计信息
func (c *EvidenceContract) GetStatistics(
	ctx contractapi.TransactionContextInterface,
) (map[string]interface{}, error) {
	resultsIterator, err := ctx.GetStub().GetStateByRange("", "")
	if err != nil {
		return nil, fmt.Errorf("failed to get state by range: %v", err)
	}
	defer resultsIterator.Close()

	totalCount := 0
	typeCount := make(map[string]int)

	for resultsIterator.HasNext() {
		queryResponse, err := resultsIterator.Next()
		if err != nil {
			continue
		}

		var evidence Evidence
		err = json.Unmarshal(queryResponse.Value, &evidence)
		if err != nil {
			continue
		}

		totalCount++
		typeCount[evidence.Type]++
	}

	stats := map[string]interface{}{
		"totalCount": totalCount,
		"typeCount":  typeCount,
		"timestamp":  time.Now().Format(time.RFC3339),
	}

	return stats, nil
}

func main() {
	chaincode, err := contractapi.NewChaincode(&EvidenceContract{})
	if err != nil {
		fmt.Printf("Error creating chaincode: %v", err)
		return
	}

	if err := chaincode.Start(); err != nil {
		fmt.Printf("Error starting chaincode: %v", err)
	}
}
